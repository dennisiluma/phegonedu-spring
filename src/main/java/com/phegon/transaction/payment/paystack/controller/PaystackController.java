package com.phegon.transaction.payment.paystack.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.phegon.enums.PaymentCurrency;
import com.phegon.response.Response;
import com.phegon.transaction.payment.paystack.service.PaystackService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.Enumeration;
import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/payments/paystack")
@Slf4j
public class PaystackController {

    private final PaystackService paystackService;

    private final ObjectMapper objectMapper;

    public PaystackController(PaystackService paystackService, ObjectMapper objectMapper) {
        this.paystackService = paystackService;
        this.objectMapper = objectMapper;
    }


    @PostMapping("/initiate-checkout")
    public ResponseEntity<Response<String>> initiateCheckout(@RequestBody List<Long> courseIds,
                                                             @RequestParam(required = false) BigDecimal totalAmount,
                                                             @RequestParam(required = false) String couponCode,
                                                             @RequestParam(required = false, defaultValue = "NGN") PaymentCurrency currency) {
        try {
            Response<String> response = paystackService.initiatePayment(courseIds, totalAmount, currency, couponCode);

            return ResponseEntity.status(response.getStatusCode()).body(response);
        } catch (Exception e) {
            log.error("Error initiating payment: {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Response.<String>builder()
                    .statusCode(HttpStatus.INTERNAL_SERVER_ERROR.value())
                    .message("Failed to initiate payment: " + e.getMessage())
                    .data(null)
                    .build());
        }
    }


    @GetMapping("/callback")
    public ResponseEntity<Response<?>> handlePaystackCallback(@RequestParam(value = "reference") String reference) {
        return ResponseEntity.ok(paystackService.verifyPayment(reference));

    }


    @PostMapping("/webhook")
    public ResponseEntity<String> handlePaystackWebhook(@RequestBody String payload, HttpServletRequest request) {

        Enumeration<String> headerNames = request.getHeaderNames();
        while (headerNames.hasMoreElements()) {
            String headerName = headerNames.nextElement();
            String headerValue = request.getHeader(headerName);
            log.info("  {}: {}", headerName, headerValue);
        }

        // Your existing verification and handling logic below...
        try {
            paystackService.handleWebhookNotification(payload, Collections
                    .list(request.getHeaderNames())
                    .stream()
                    .collect(Collectors.toMap(
                            key -> key,
                            request::getHeader,
                            (oldValue, newValue) -> newValue)
                    ));

            return ResponseEntity.ok("Webhook processed successfully.");

        } catch (Exception e) {
            log.error("Error processing Paystack webhook: {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Error processing webhook.");
        }
    }
}