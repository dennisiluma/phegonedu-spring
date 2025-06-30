package com.phegonedu.transaction.payment.paystack.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class PaystackWebhookEvent {
    private String event; // e.g., "charge.success", "charge.failed", "charge.dispute.create"
    private VerifyPaymentResponseData data; // Directly references the flattened data DTO
}