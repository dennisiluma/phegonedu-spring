package com.phegonedu.enrollment.dto;

import com.phegonedu.enums.PaymentCurrency;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class EnrollmentRequest {

    private Long courseId;
    private BigDecimal totalAmount;
    private PaymentCurrency currency;
    private String couponCode;

}