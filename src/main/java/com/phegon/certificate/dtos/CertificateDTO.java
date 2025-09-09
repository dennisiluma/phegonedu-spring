package com.phegon.certificate.dtos;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CertificateDTO {

    private Long id;

    private String recipientName;

    private String certificateNumber;

    private String imageUrl;

    private String pdfUrl;

    private LocalDateTime issuedAt;

}