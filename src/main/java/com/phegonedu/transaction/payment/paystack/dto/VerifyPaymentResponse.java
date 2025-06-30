package com.phegonedu.transaction.payment.paystack.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class VerifyPaymentResponse {
    private boolean status;
    private String message;
    private VerifyPaymentResponseData data; // References the flat data DTO
}