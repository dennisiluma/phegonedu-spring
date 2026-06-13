package com.phegon.lunchpad.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "lunchpad_candidates")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LunchpadCandidate {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(length = 50)
    private String whatsapp;

    @Column(nullable = false, length = 100)
    private String track;

    @Column(columnDefinition = "TEXT")
    private String comments;

    private Boolean hasInternet;

    private Boolean hasDevice;

    // Assessment Scores
    @Column(name = "overall_percentage", nullable = false)
    private Integer overallPercentage;

    @Column(name = "web_dev_percentage", nullable = false)
    private Integer webDevPercentage;

    @Column(name = "math_percentage", nullable = false)
    private Integer mathPercentage;

    @Column(name = "logical_percentage", nullable = false)
    private Integer logicalPercentage;

    @Column(name = "english_percentage", nullable = false)
    private Integer englishPercentage;

    @Column(name = "mixed_percentage", nullable = false)
    private Integer mixedPercentage;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

}