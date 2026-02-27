package com.demo.fabric.service;

import com.demo.fabric.model.Certificate;
import com.demo.fabric.model.IssueCertificateRequest;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.hyperledger.fabric.client.*;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.List;

/**
 * CertificateService
 *
 * This is where the Spring Boot app actually talks to the blockchain.
 *
 * The flow for every call:
 *   Gateway → Network (channel) → Contract → Transaction
 *
 * Channel choice:
 *   - "publiccerts" = all 3 orgs, public certificates
 *   - "unichannel"  = Org1 & Org2 only, private data
 *
 * Transaction types:
 *   - submitTransaction()   → writes to the ledger (endorsement + ordering + commit)
 *   - evaluateTransaction() → reads from the ledger (query only, no ledger write)
 */
@Service
public class CertificateService {

    private final Gateway gateway;
    private final ObjectMapper objectMapper = new ObjectMapper();

    // The chaincode name (must match what we deployed with deploy-chaincode.sh)
    private static final String CHAINCODE_NAME = "certificate";

    public CertificateService(Gateway gateway) {
        this.gateway = gateway;
    }

    // =========================================================================
    // WRITE OPERATIONS
    // =========================================================================

    /**
     * Issue a certificate on a specific channel.
     *
     * @param channelName "publiccerts" or "unichannel"
     * @param request     the certificate details
     * @return the created Certificate
     */
    public Certificate issueCertificate(String channelName,
                                        IssueCertificateRequest request) throws Exception {

        // Get the contract for this channel
        Contract contract = getContract(channelName);

        // submitTransaction calls the chaincode's issueCertificate function
        // The call flow: Spring Boot → Peer (endorsement) → Orderer → all peers commit
        byte[] result = contract.submitTransaction(
            "issueCertificate",
            request.getCertificateId(),
            request.getStudentName(),
            request.getDegree(),
            request.getIssuingOrg(),
            request.getIssueDate()
        );

        return objectMapper.readValue(result, Certificate.class);
    }

    /**
     * Revoke a certificate (only the issuing org can do this — enforced in chaincode).
     */
    public Certificate revokeCertificate(String channelName,
                                         String certificateId) throws Exception {
        Contract contract = getContract(channelName);

        byte[] result = contract.submitTransaction("revokeCertificate", certificateId);

        return objectMapper.readValue(result, Certificate.class);
    }

    // =========================================================================
    // READ OPERATIONS
    // =========================================================================

    /**
     * Get a single certificate by ID.
     *
     * evaluateTransaction = read-only, does NOT write to the ledger,
     * does NOT go through the orderer, much faster.
     */
    public Certificate getCertificate(String channelName,
                                      String certificateId) throws Exception {
        Contract contract = getContract(channelName);

        byte[] result = contract.evaluateTransaction("getCertificate", certificateId);

        return objectMapper.readValue(result, Certificate.class);
    }

    /**
     * Verify a certificate — returns whether it's genuine and active.
     * Returns raw JSON string (the chaincode returns a VerificationResult).
     */
    public String verifyCertificate(String channelName,
                                    String certificateId) throws Exception {
        Contract contract = getContract(channelName);

        byte[] result = contract.evaluateTransaction("verifyCertificate", certificateId);

        return new String(result);
    }

    /**
     * Get all certificates on a channel.
     */
    public List<Certificate> getAllCertificates(String channelName) throws Exception {
        Contract contract = getContract(channelName);

        byte[] result = contract.evaluateTransaction("getAllCertificates");

        Certificate[] certs = objectMapper.readValue(result, Certificate[].class);
        return Arrays.asList(certs);
    }

    /**
     * Get certificates issued by a specific organisation.
     */
    public List<Certificate> getCertificatesByOrg(String channelName,
                                                   String org) throws Exception {
        Contract contract = getContract(channelName);

        byte[] result = contract.evaluateTransaction("getCertificatesByOrg", org);

        Certificate[] certs = objectMapper.readValue(result, Certificate[].class);
        return Arrays.asList(certs);
    }

    // ─── Helper: get the contract for a given channel ────────────────────────
    private Contract getContract(String channelName) {
        // gateway.getNetwork(channelName) returns a Network object representing
        // one Fabric channel. Think of it as "tuning to a channel".
        Network network = gateway.getNetwork(channelName);

        // network.getContract(name) returns the deployed chaincode contract
        return network.getContract(CHAINCODE_NAME);
    }
}
