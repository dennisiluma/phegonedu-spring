package com.phegonedu.transaction.payment.paystack.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class InitializePaymentResponse {
    private boolean status;
    private String message;
    private InitializePaymentResponseData data; // References the flat data DTO
}