package com.demo.fabric.chaincode;

import org.hyperledger.fabric.contract.annotation.DataType;
import org.hyperledger.fabric.contract.annotation.Property;

/**
 * Certificate
 *
 * This is the data model stored on the blockchain.
 * Think of it like a row in a shared, immutable database.
 *
 * When we call issueCertificate(), one of these objects gets
 * serialised to JSON and saved to the ledger.
 */
@DataType()
public class Certificate {

    // Unique ID for this certificate (e.g. "CERT-001")
    @Property()
    private String certificateId;

    // Full name of the student who earned the certificate
    @Property()
    private String studentName;

    // The degree/qualification (e.g. "BSc Computer Science")
    @Property()
    private String degree;

    // Which organisation issued it (e.g. "UniversityA", "UniversityB")
    @Property()
    private String issuingOrg;

    // ISO date of issue (e.g. "2024-06-15")
    @Property()
    private String issueDate;

    // Status: "ACTIVE" or "REVOKED"
    @Property()
    private String status;

    // The MSP ID of the org that called the transaction — stored for audit
    @Property()
    private String issuedByMspId;

    // ─── Constructor ────────────────────────────────────────────────────────

    public Certificate() {}

    public Certificate(String certificateId,
                       String studentName,
                       String degree,
                       String issuingOrg,
                       String issueDate,
                       String issuedByMspId) {
        this.certificateId  = certificateId;
        this.studentName    = studentName;
        this.degree         = degree;
        this.issuingOrg     = issuingOrg;
        this.issueDate      = issueDate;
        this.issuedByMspId  = issuedByMspId;
        this.status         = "ACTIVE";
    }

    // ─── Getters & Setters ───────────────────────────────────────────────────

    public String getCertificateId()              { return certificateId; }
    public void   setCertificateId(String id)     { this.certificateId = id; }

    public String getStudentName()                { return studentName; }
    public void   setStudentName(String name)     { this.studentName = name; }

    public String getDegree()                     { return degree; }
    public void   setDegree(String degree)        { this.degree = degree; }

    public String getIssuingOrg()                 { return issuingOrg; }
    public void   setIssuingOrg(String org)       { this.issuingOrg = org; }

    public String getIssueDate()                  { return issueDate; }
    public void   setIssueDate(String date)       { this.issueDate = date; }

    public String getStatus()                     { return status; }
    public void   setStatus(String status)        { this.status = status; }

    public String getIssuedByMspId()              { return issuedByMspId; }
    public void   setIssuedByMspId(String mspId)  { this.issuedByMspId = mspId; }
}
