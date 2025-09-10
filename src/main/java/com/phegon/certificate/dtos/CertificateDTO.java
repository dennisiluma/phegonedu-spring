package com.phegon.certificate.dtos;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Data;

import java.time.LocalDateTime;


@Data
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public class CertificateDTO {

    private Long id;

    private String recipientName;

    private String certificateNumber;

    private String imageUrl;

    private String pdfUrl;

    private LocalDateTime issuedAt;

    //for creating certificate request
    private String email;
    private String courseTitle;

}