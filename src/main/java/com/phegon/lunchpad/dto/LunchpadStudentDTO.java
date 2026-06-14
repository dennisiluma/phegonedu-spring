package com.phegon.lunchpad.dto;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;


@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LunchpadStudentDTO {

    private Long id;

    private String name;

    private String email;

    private String whatsapp;

    private String hasInternet;

    private String hasDevice;

    private String track;

    private String comments;

    // Assessment Scores
    private Integer overallPercentage;

    private Integer webDevPercentage;

    private Integer mathPercentage;

    private Integer logicalPercentage;

    private Integer englishPercentage;

    private Integer mixedPercentage;

    private LocalDateTime createdAt;

}