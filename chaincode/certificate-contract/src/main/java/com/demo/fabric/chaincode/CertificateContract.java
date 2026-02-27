package com.demo.fabric.chaincode;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import org.hyperledger.fabric.contract.Context;
import org.hyperledger.fabric.contract.ContractInterface;
import org.hyperledger.fabric.contract.annotation.Contract;
import org.hyperledger.fabric.contract.annotation.Default;
import org.hyperledger.fabric.contract.annotation.Info;
import org.hyperledger.fabric.contract.annotation.Transaction;
import org.hyperledger.fabric.shim.ChaincodeException;
import org.hyperledger.fabric.shim.ChaincodeStub;
import org.hyperledger.fabric.shim.ledger.KeyValue;
import org.hyperledger.fabric.shim.ledger.QueryResultsIterator;

import java.util.ArrayList;
import java.util.List;

/**
 * CertificateContract — the smart contract.
 *
 * This class is deployed to the Hyperledger Fabric blockchain.
 * Every method annotated with @Transaction is a "transaction function"
 * that clients (like our Spring Boot app) can call.
 *
 * Two types of transactions:
 *   - submitTransaction → writes to the ledger (creates/changes data)
 *   - evaluateTransaction → reads from the ledger (does NOT write)
 *
 * This contract runs on BOTH channels:
 *   - publiccerts  (Org1, Org2, Org3 can all call it)
 *   - unichannel   (only Org1 & Org2 can call it — Org3 has no access)
 */
@Contract(
    name = "CertificateContract",
    info = @Info(
        title   = "Certificate Contract",
        description = "Smart contract for issuing and verifying academic certificates",
        version = "1.0.0"
    )
)
@Default  // Marks this as the default contract in the package
public class CertificateContract implements ContractInterface {

    private final Gson gson = new GsonBuilder().setPrettyPrinting().create();

    // =========================================================================
    // WRITE TRANSACTIONS (submitTransaction)
    // =========================================================================

    /**
     * issueCertificate — creates a new certificate on the blockchain.
     *
     * Called by: UniversityA or UniversityB (via Spring Boot app)
     * Channel:   publiccerts OR unichannel
     *
     * Example call from Spring Boot:
     *   contract.submitTransaction("issueCertificate",
     *       "CERT-001", "Alice Smith", "BSc Computer Science",
     *       "UniversityA", "2024-06-15");
     */
    @Transaction(intent = Transaction.TYPE.SUBMIT)
    public Certificate issueCertificate(Context ctx,
                                        String certificateId,
                                        String studentName,
                                        String degree,
                                        String issuingOrg,
                                        String issueDate) {

        ChaincodeStub stub = ctx.getStub();

        // Check the certificate doesn't already exist
        if (certificateExists(ctx, certificateId)) {
            throw new ChaincodeException(
                "Certificate " + certificateId + " already exists",
                "CERTIFICATE_ALREADY_EXISTS"
            );
        }

        // Get the MSP ID of whoever is calling this transaction
        // This is cryptographically verified — it can't be faked
        String callerMspId = ctx.getClientIdentity().getMSPID();

        // Create the certificate object
        Certificate cert = new Certificate(
            certificateId,
            studentName,
            degree,
            issuingOrg,
            issueDate,
            callerMspId
        );

        // Serialise to JSON and save to the ledger
        // The key is the certificateId — this is how we look it up later
        stub.putStringState(certificateId, gson.toJson(cert));

        // Emit an event so external systems can listen for new certificates
        stub.setEvent("CertificateIssued", gson.toJson(cert).getBytes());

        return cert;
    }

    /**
     * revokeCertificate — marks a certificate as REVOKED.
     *
     * IMPORTANT: Only the organisation that issued the certificate can revoke it.
     * This demonstrates access control in smart contracts.
     *
     * Called by: the issuing org only
     */
    @Transaction(intent = Transaction.TYPE.SUBMIT)
    public Certificate revokeCertificate(Context ctx, String certificateId) {
        ChaincodeStub stub = ctx.getStub();

        // Fetch the existing certificate
        Certificate cert = fetchCertificate(ctx, certificateId);

        // Check that the caller is the same org that issued the certificate
        String callerMspId = ctx.getClientIdentity().getMSPID();
        if (!callerMspId.equals(cert.getIssuedByMspId())) {
            throw new ChaincodeException(
                "Only the issuing org (" + cert.getIssuedByMspId() + ") can revoke this certificate. " +
                "Caller is: " + callerMspId,
                "UNAUTHORIZED_REVOCATION"
            );
        }

        if ("REVOKED".equals(cert.getStatus())) {
            throw new ChaincodeException(
                "Certificate " + certificateId + " is already revoked",
                "ALREADY_REVOKED"
            );
        }

        // Update status and save back to ledger
        cert.setStatus("REVOKED");
        stub.putStringState(certificateId, gson.toJson(cert));

        stub.setEvent("CertificateRevoked", gson.toJson(cert).getBytes());

        return cert;
    }

    // =========================================================================
    // READ TRANSACTIONS (evaluateTransaction — does NOT modify ledger)
    // =========================================================================

    /**
     * getCertificate — retrieves a single certificate by its ID.
     *
     * Called by: any org on the channel (anyone can verify a certificate)
     * This is a READ — it does not write to the ledger.
     */
    @Transaction(intent = Transaction.TYPE.EVALUATE)
    public Certificate getCertificate(Context ctx, String certificateId) {
        return fetchCertificate(ctx, certificateId);
    }

    /**
     * verifyCertificate — checks if a certificate is genuine and active.
     *
     * Returns a simple verification result as JSON:
     *   { "certificateId": "CERT-001", "valid": true, "status": "ACTIVE", ... }
     *
     * Anyone — including Org3 (Ministry) on publiccerts — can call this
     * to verify that a certificate is legitimate.
     */
    @Transaction(intent = Transaction.TYPE.EVALUATE)
    public String verifyCertificate(Context ctx, String certificateId) {
        ChaincodeStub stub = ctx.getStub();
        String certJson = stub.getStringState(certificateId);

        if (certJson == null || certJson.isEmpty()) {
            return gson.toJson(new VerificationResult(
                certificateId, false, "NOT_FOUND", null, null, null
            ));
        }

        Certificate cert = gson.fromJson(certJson, Certificate.class);
        boolean isValid  = "ACTIVE".equals(cert.getStatus());

        return gson.toJson(new VerificationResult(
            certificateId,
            isValid,
            cert.getStatus(),
            cert.getStudentName(),
            cert.getDegree(),
            cert.getIssuingOrg()
        ));
    }

    /**
     * getAllCertificates — returns all certificates on this channel.
     *
     * Uses a range query to iterate over all keys in the ledger.
     * Note: on publiccerts, Ministry (Org3) can call this too.
     *       On unichannel, only Org1 & Org2 can call it.
     */
    @Transaction(intent = Transaction.TYPE.EVALUATE)
    public String getAllCertificates(Context ctx) {
        ChaincodeStub stub = ctx.getStub();
        List<Certificate> results = new ArrayList<>();

        // Empty start/end key means "get all keys"
        QueryResultsIterator<KeyValue> iterator = stub.getStateByRange("", "");

        try {
            for (KeyValue kv : iterator) {
                String json = kv.getStringValue();
                if (json != null && !json.isEmpty()) {
                    try {
                        Certificate cert = gson.fromJson(json, Certificate.class);
                        results.add(cert);
                    } catch (Exception e) {
                        // Skip non-certificate entries (e.g. from other contracts)
                    }
                }
            }
        } finally {
            try { iterator.close(); } catch (Exception e) { /* ignore */ }
        }

        return gson.toJson(results);
    }

    /**
     * getCertificatesByOrg — returns all certificates issued by a specific org.
     *
     * Demonstrates rich queries (requires CouchDB as state database).
     * For LevelDB (default), we iterate and filter manually.
     */
    @Transaction(intent = Transaction.TYPE.EVALUATE)
    public String getCertificatesByOrg(Context ctx, String issuingOrg) {
        ChaincodeStub stub = ctx.getStub();
        List<Certificate> results = new ArrayList<>();

        QueryResultsIterator<KeyValue> iterator = stub.getStateByRange("", "");
        try {
            for (KeyValue kv : iterator) {
                String json = kv.getStringValue();
                if (json != null && !json.isEmpty()) {
                    try {
                        Certificate cert = gson.fromJson(json, Certificate.class);
                        if (issuingOrg.equals(cert.getIssuingOrg())) {
                            results.add(cert);
                        }
                    } catch (Exception e) { /* skip */ }
                }
            }
        } finally {
            try { iterator.close(); } catch (Exception e) { /* ignore */ }
        }

        return gson.toJson(results);
    }

    // =========================================================================
    // PRIVATE HELPERS
    // =========================================================================

    private boolean certificateExists(Context ctx, String certificateId) {
        String certJson = ctx.getStub().getStringState(certificateId);
        return certJson != null && !certJson.isEmpty();
    }

    private Certificate fetchCertificate(Context ctx, String certificateId) {
        String certJson = ctx.getStub().getStringState(certificateId);
        if (certJson == null || certJson.isEmpty()) {
            throw new ChaincodeException(
                "Certificate " + certificateId + " does not exist",
                "CERTIFICATE_NOT_FOUND"
            );
        }
        return gson.fromJson(certJson, Certificate.class);
    }

    // ─── Inner class for verification results ───────────────────────────────

    private static class VerificationResult {
        String  certificateId;
        boolean valid;
        String  status;
        String  studentName;
        String  degree;
        String  issuingOrg;

        VerificationResult(String certificateId, boolean valid, String status,
                           String studentName, String degree, String issuingOrg) {
            this.certificateId = certificateId;
            this.valid         = valid;
            this.status        = status;
            this.studentName   = studentName;
            this.degree        = degree;
            this.issuingOrg    = issuingOrg;
        }
    }
}
