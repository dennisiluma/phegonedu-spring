package com.phegon.certificate.controller;

import com.phegon.auth_user.entity.User;
import com.phegon.auth_user.service.UserService;
import com.phegon.certificate.dtos.CertificateDTO;
import com.phegon.certificate.entity.Certificate;
import com.phegon.certificate.repositories.CertificateRepository;
import com.phegon.certificate.services.CertificateService;
import com.phegon.response.Response;
import lombok.RequiredArgsConstructor;
import org.modelmapper.ModelMapper;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/certificates")
@RequiredArgsConstructor
public class CertificateController {

    private final CertificateRepository certificateRepository;
    private final CertificateService certificateService;

    @GetMapping("/my-certificates")
    public ResponseEntity<Response<List<CertificateDTO>>> getMyCertificates() {
       return ResponseEntity.ok(certificateService.getMyCertificates());
    }

    @GetMapping("/verify/{certificateNumber}")
    public ResponseEntity<Response<CertificateDTO>> verifyCertificate(@PathVariable String certificateNumber) {
        return ResponseEntity.ok(certificateService.verifyCertificate(certificateNumber));


    }
}
