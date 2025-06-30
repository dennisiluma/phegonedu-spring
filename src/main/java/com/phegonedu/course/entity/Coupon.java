package com.phegonedu.course.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "coupons")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Coupon {


    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String code; //e.g., "SUMMER50", "FIRSTBUY"

    // Discount percentage as a decimal (e.g., 0.50 for 50%, 0.25 for 25%)
    @Column(precision = 5, scale = 2, nullable = false) // Max 99.99%
    private BigDecimal discountPercentage;

    private boolean isActive;

    private LocalDateTime expirationDate;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "applicable_course_id", nullable = false)
    private Course applicableCourse;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;


}