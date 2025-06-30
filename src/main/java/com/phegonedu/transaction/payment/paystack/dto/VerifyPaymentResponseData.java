package com.phegonedu.transaction.payment.paystack.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class VerifyPaymentResponseData {
    private Long id; // Paystack's internal transaction ID
    private String domain;
    private String status; // e.g., "success", "failed", "abandoned"
    private String reference; // Your txRef
    private String amount; // In kobo/cents
    private String gateway_response;
    private String currency;
    private String channel; // e.g., "card", "bank_transfer"
    // Add more fields if needed, like customer, authorization, fees, etc.
}