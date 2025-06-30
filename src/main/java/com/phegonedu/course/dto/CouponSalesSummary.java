package com.phegonedu.course.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CouponSalesSummary {

    private String couponCode;
    private String courseTitle;
    private BigDecimal discountPercentage;
    private Boolean isActive;
    private LocalDateTime expirationDate;
    private Long totalUsers;
    private BigDecimal totalRevenueGenerated;
    private BigDecimal totalAmountToPayOut;

}