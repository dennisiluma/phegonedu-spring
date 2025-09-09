package com.phegon.certificate.controller;

import com.phegon.auth_user.entity.User;
import com.phegon.auth_user.service.UserService;
import com.phegon.certificate.dtos.CertificateDTO;
import com.phegon.certificate.repositories.CertificateRepository;
import com.phegon.certificate.services.CertificateService;
import com.phegon.course.entity.Course;
import com.phegon.course.repo.CourseRepository;
import com.phegon.exceptions.NotFoundException;
import com.phegon.response.Response;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/certificates")
@RequiredArgsConstructor
public class CertificateController {

    private final UserService userService;
    private final CertificateService certificateService;
    private final CourseRepository courseRepository;

    @GetMapping("/my-certificates")
    public ResponseEntity<Response<List<CertificateDTO>>> getMyCertificates() {
       return ResponseEntity.ok(certificateService.getMyCertificates());
    }

    @GetMapping("/verify/{certificateNumber}")
    public ResponseEntity<Response<CertificateDTO>> verifyCertificate(@PathVariable String certificateNumber) {
        return ResponseEntity.ok(certificateService.verifyCertificate(certificateNumber));

    }

//    //DUMMY API TO GENERATE CERTIFICATE.
//    @GetMapping("/generate-certificate")
//    public void generateCertificate() {
//        User user = userService.getCurrentLoggedInUser();
//        Course course = courseRepository.findById(1L).orElseThrow(()-> new NotFoundException("Course Not Found"));
//        certificateService.generateAndSaveCertificate(user, course);
//    }
}
