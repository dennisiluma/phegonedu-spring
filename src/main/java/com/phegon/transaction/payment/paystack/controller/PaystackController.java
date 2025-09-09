package com.phegon.transaction.payment.paystack.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.phegon.enums.PaymentCurrency;
import com.phegon.response.Response;
import com.phegon.transaction.payment.paystack.service.PaystackService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.Enumeration;
import java.util.List;
import java.util.Map;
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
//    @PostMapping("/webhook")
//    public ResponseEntity<String> handlePaystackWebhook(@RequestBody String payload,
//                                                        @RequestHeader Map<String, String> headers) {
//        try {
//            paystackService.handleWebhookNotification(payload, headers);
//            return ResponseEntity.ok("Webhook received and processed successfully.");
//        } catch (SecurityException e) {
//            log.error("Security error processing Paystack webhook: {}", e.getMessage());
//            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Webhook signature verification failed.");
//        } catch (IllegalArgumentException e) {
//            log.error("Bad request processing Paystack webhook: {}", e.getMessage());
//            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Invalid webhook payload.");
//        } catch (Exception e) {
//            log.error("Error processing Paystack webhook: {}", e.getMessage(), e);
//            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Error processing webhook.");
//        }
//    }




    @PostMapping("/webhook")
    public ResponseEntity<String> handlePaystackWebhook(@RequestBody String payload, HttpServletRequest request) {

        // Log the entire request for debugging
        log.info("--- START OF INCOMING PAYSTACK WEBHOOK REQUEST ---");
        log.info("Request Method: {}", request.getMethod());
        log.info("Request URI: {}", request.getRequestURI());

        // Log all headers received
        log.info("Request Headers:");
        Enumeration<String> headerNames = request.getHeaderNames();
        while (headerNames.hasMoreElements()) {
            String headerName = headerNames.nextElement();
            String headerValue = request.getHeader(headerName);
            log.info("  {}: {}", headerName, headerValue);
        }

        // Log the request body
        log.info("Request Body (Payload): {}", payload);
        log.info("--- END OF INCOMING PAYSTACK WEBHOOK REQUEST ---");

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
            return ResponseEntity.ok("Webhook received successfully.");
        } catch (Exception e) {
            log.error("Error processing Paystack webhook: {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Error processing webhook.");
        }
    }
}