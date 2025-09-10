package com.phegon.certificate.controller;

import com.phegon.certificate.dtos.CertificateDTO;
import com.phegon.certificate.services.CertificateService;
import com.phegon.response.Response;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/certificates")
@RequiredArgsConstructor
public class CertificateController {

    private final CertificateService certificateService;

    @GetMapping("/my-certificates")
    public ResponseEntity<Response<List<CertificateDTO>>> getMyCertificates() {
        return ResponseEntity.ok(certificateService.getMyCertificates());
    }

    @GetMapping("/verify")
    public ResponseEntity<Response<CertificateDTO>> verifyCertificate(@RequestParam String number) {
        return ResponseEntity.ok(certificateService.verifyCertificate(number));
    }

    //DUMMY API TO GENERATE CERTIFICATE.
    @PreAuthorize("hasAuthority('ADMIN')")
    @PostMapping("/generate-certificate")
    public ResponseEntity<Response<CertificateDTO>> generateAndSaveCertificateManual(@RequestBody CertificateDTO certificateDTO) {
        return ResponseEntity.ok(certificateService.generateAndSaveCertificateManual(certificateDTO));
    }

}
