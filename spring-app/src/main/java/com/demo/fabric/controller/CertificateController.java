package com.demo.fabric.controller;

import com.demo.fabric.model.Certificate;
import com.demo.fabric.model.IssueCertificateRequest;
import com.demo.fabric.service.CertificateService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * CertificateController — the REST API.
 *
 * All endpoints accept a "channel" query parameter to choose which
 * blockchain channel to use:
 *   - ?channel=publiccerts  (default) — all orgs
 *   - ?channel=unichannel             — Org1 & Org2 only
 *
 * ─────────────────────────────────────────────────────────────────────
 * ENDPOINTS SUMMARY:
 *
 *   POST   /api/certificates
 *          Issue a new certificate
 *
 *   GET    /api/certificates
 *          List all certificates on the channel
 *
 *   GET    /api/certificates/{id}
 *          Get a single certificate
 *
 *   GET    /api/certificates/{id}/verify
 *          Verify a certificate is genuine and active
 *
 *   GET    /api/certificates/org/{orgName}
 *          List certificates by issuing organisation
 *
 *   DELETE /api/certificates/{id}/revoke
 *          Revoke a certificate (issuing org only)
 *
 * ─────────────────────────────────────────────────────────────────────
 */
@RestController
@RequestMapping("/api/certificates")
public class CertificateController {

    private final CertificateService certificateService;

    public CertificateController(CertificateService certificateService) {
        this.certificateService = certificateService;
    }

    // ─── Issue a certificate ─────────────────────────────────────────────────
    /**
     * POST /api/certificates?channel=publiccerts
     *
     * Request body:
     * {
     *   "certificateId": "CERT-001",
     *   "studentName":   "Alice Smith",
     *   "degree":        "BSc Computer Science",
     *   "issuingOrg":    "UniversityA",
     *   "issueDate":     "2024-06-15"
     * }
     */
    @PostMapping
    public ResponseEntity<?> issueCertificate(
            @RequestBody IssueCertificateRequest request,
            @RequestParam(defaultValue = "publiccerts") String channel) {
        try {
            Certificate cert = certificateService.issueCertificate(channel, request);
            return ResponseEntity.status(HttpStatus.CREATED).body(cert);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(errorBody(e.getMessage()));
        }
    }

    // ─── Get all certificates ────────────────────────────────────────────────
    /**
     * GET /api/certificates?channel=publiccerts
     */
    @GetMapping
    public ResponseEntity<?> getAllCertificates(
            @RequestParam(defaultValue = "publiccerts") String channel) {
        try {
            List<Certificate> certs = certificateService.getAllCertificates(channel);
            return ResponseEntity.ok(certs);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(errorBody(e.getMessage()));
        }
    }

    // ─── Get a single certificate ────────────────────────────────────────────
    /**
     * GET /api/certificates/CERT-001?channel=publiccerts
     */
    @GetMapping("/{certificateId}")
    public ResponseEntity<?> getCertificate(
            @PathVariable String certificateId,
            @RequestParam(defaultValue = "publiccerts") String channel) {
        try {
            Certificate cert = certificateService.getCertificate(channel, certificateId);
            return ResponseEntity.ok(cert);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(errorBody(e.getMessage()));
        }
    }

    // ─── Verify a certificate ────────────────────────────────────────────────
    /**
     * GET /api/certificates/CERT-001/verify?channel=publiccerts
     *
     * Response (if valid):
     * { "certificateId": "CERT-001", "valid": true, "status": "ACTIVE", ... }
     *
     * This is what the Ministry (Org3) would call to verify a degree is real.
     */
    @GetMapping("/{certificateId}/verify")
    public ResponseEntity<?> verifyCertificate(
            @PathVariable String certificateId,
            @RequestParam(defaultValue = "publiccerts") String channel) {
        try {
            String result = certificateService.verifyCertificate(channel, certificateId);
            // result is already JSON from the chaincode, return it directly
            return ResponseEntity.ok().body(result);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(errorBody(e.getMessage()));
        }
    }

    // ─── Get certificates by issuing org ─────────────────────────────────────
    /**
     * GET /api/certificates/org/UniversityA?channel=publiccerts
     */
    @GetMapping("/org/{orgName}")
    public ResponseEntity<?> getCertificatesByOrg(
            @PathVariable String orgName,
            @RequestParam(defaultValue = "publiccerts") String channel) {
        try {
            List<Certificate> certs = certificateService.getCertificatesByOrg(channel, orgName);
            return ResponseEntity.ok(certs);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(errorBody(e.getMessage()));
        }
    }

    // ─── Revoke a certificate ────────────────────────────────────────────────
    /**
     * DELETE /api/certificates/CERT-001/revoke?channel=publiccerts
     *
     * Only the issuing org can revoke — enforced in the chaincode.
     */
    @DeleteMapping("/{certificateId}/revoke")
    public ResponseEntity<?> revokeCertificate(
            @PathVariable String certificateId,
            @RequestParam(defaultValue = "publiccerts") String channel) {
        try {
            Certificate cert = certificateService.revokeCertificate(channel, certificateId);
            return ResponseEntity.ok(cert);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(errorBody(e.getMessage()));
        }
    }

    private Map<String, String> errorBody(String message) {
        return Map.of("error", message);
    }
}
