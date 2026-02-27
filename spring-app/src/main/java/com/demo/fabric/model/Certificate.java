package com.demo.fabric.model;

/**
 * Certificate DTO (Data Transfer Object)
 *
 * This is the Java object the Spring Boot app uses to represent
 * a certificate when receiving/sending HTTP requests and responses.
 *
 * It mirrors the Certificate class in the chaincode.
 */
public class Certificate {

    private String certificateId;
    private String studentName;
    private String degree;
    private String issuingOrg;
    private String issueDate;
    private String status;
    private String issuedByMspId;

    public Certificate() {}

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
