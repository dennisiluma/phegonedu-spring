package com.phegonedu.transaction.payment.paystack.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class InitializePaymentRequest {
    private String email;
    private String amount; // In kobo/cents
    private String reference; // Your unique transaction reference
    @JsonProperty("callback_url")
    private String callbackUrl; // URL Paystack redirects to after payment
    private String currency; // e.g., NGN, USD
    @JsonProperty("metadata")
    private Map<String, Object> metadata; // Optional: To pass extra info
}