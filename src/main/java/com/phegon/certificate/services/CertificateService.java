package com.phegon.certificate.services;

import com.phegon.auth_user.entity.User;
import com.phegon.certificate.dtos.CertificateDTO;
import com.phegon.course.entity.Course;
import com.phegon.response.Response;

import java.util.List;

public interface CertificateService {

    void generateAndSaveCertificate(User student, Course course);

    Response<CertificateDTO> verifyCertificate(String certificateNumber);

    Response<List<CertificateDTO>> getMyCertificates();
    Response<CertificateDTO> generateAndSaveCertificateManual(CertificateDTO certificateDTO);

}