package com.phegon.certificate.entity;

import com.phegon.auth_user.entity.User;
import com.phegon.course.entity.Course;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Data
@Builder
@Table(name = "certificates")
@NoArgsConstructor
@AllArgsConstructor
public class Certificate {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "course_id", nullable = false)
    private Course course;

    private String recipientName; // Full name of the user

    private String certificateNumber;

    @Column(name = "image_url")
    private String imageUrl; // R2 URL for the certificate image

    @Column(name = "pdf_url")
    private String pdfUrl; // R2 URL for the certificate PDF



    private LocalDateTime issuedAt;

}