package com.phegon.enrollment.dto;

import com.phegon.enums.PaymentCurrency;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class EnrollmentRequest {

    private Long courseId;
    private BigDecimal totalAmount;
    private PaymentCurrency currency;
    private String couponCode;

}