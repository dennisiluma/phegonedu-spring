package com.phegonedu.transaction.payment.paystack.controller;

import com.phegonedu.enums.PaymentCurrency;
import com.phegonedu.response.Response;
import com.phegonedu.transaction.payment.paystack.service.PaystackService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/payments/paystack")
@Slf4j
@RequiredArgsConstructor
public class PaystackController {

    private final PaystackService paystackService;

    /**
     * Initiates a payment checkout process.
     * This endpoint is called by your frontend to start a new payment.
     *
     * @param courseIds   A list of course IDs to be enrolled.
     * @param totalAmount The total amount for the payment (optional, calculated if not provided).
     * @param currency    The currency for the payment (defaults to NGN).
     * @return A response containing the Paystack authorization URL for redirection.
     */
    @PostMapping("/initiate-checkout")
    public ResponseEntity<Response<String>> initiateCheckout(@RequestBody List<Long> courseIds,
                                                             @RequestParam(required = false) BigDecimal totalAmount,
                                                             @RequestParam(required = false) String couponCode,
                                                             @RequestParam(required = false, defaultValue = "NGN") PaymentCurrency currency) {
        try {
            Response<String> response = paystackService.initiatePayment(courseIds, totalAmount, currency,couponCode);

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

    /**
     * Handles the callback from Paystack after a payment attempt.
     * Your frontend will typically redirect the user to this URL.
     *
     * @param txRef     The transaction reference from Paystack's query parameters.
     * @param reference An alias for txRef, also from Paystack.
     * @return A message indicating that the payment callback has been received and is being processed.
     */
    @GetMapping("/callback")
    public ResponseEntity<Response<?>> handlePaystackCallback(@RequestParam(value = "trxref", required = false) String txRef,
                                                              @RequestParam(value = "reference", required = true) String reference) {
        log.info("Received Paystack callback. Transaction Reference (trxref): {}, Reference: {}", txRef, reference);

        return ResponseEntity.ok(paystackService.verifyPayment(reference));

    }

    /**
     * Receives and processes Paystack's server-to-server webhook notifications.
     * This is the most reliable way to get payment status updates.
     *
     * @param payload The raw JSON payload from Paystack.
     * @param headers All HTTP headers, including the X-Paystack-Signature for verification.
     * @return A response indicating the success or failure of webhook processing.
     */
    @PostMapping("/webhook")
    public ResponseEntity<String> handlePaystackWebhook(@RequestBody String payload,
                                                        @RequestHeader Map<String, String> headers) {
        log.info("Received Paystack webhook. Event data (first 100 chars): {}", payload.substring(0, Math.min(payload.length(), 100)));

        try {
            paystackService.handleWebhookNotification(payload, headers);
            return ResponseEntity.ok("Webhook received and processed successfully.");
        } catch (SecurityException e) {
            log.error("Security error processing Paystack webhook: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Webhook signature verification failed.");
        } catch (IllegalArgumentException e) {
            log.error("Bad request processing Paystack webhook: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Invalid webhook payload.");
        } catch (Exception e) {
            log.error("Error processing Paystack webhook: {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Error processing webhook.");
        }
    }
}