package com.demo.fabric.model;

/**
 * Request body for POST /api/certificates
 *
 * Example JSON:
 * {
 *   "certificateId": "CERT-001",
 *   "studentName":   "Alice Smith",
 *   "degree":        "BSc Computer Science",
 *   "issuingOrg":    "UniversityA",
 *   "issueDate":     "2024-06-15"
 * }
 */
public class IssueCertificateRequest {

    private String certificateId;
    private String studentName;
    private String degree;
    private String issuingOrg;
    private String issueDate;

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
}
