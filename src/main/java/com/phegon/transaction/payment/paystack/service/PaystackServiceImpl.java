package com.phegon.transaction.payment.paystack.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.phegon.auth_user.entity.User;
import com.phegon.auth_user.service.UserService;
import com.phegon.cart.entity.Cart;
import com.phegon.cart.repositories.CartRepository;
import com.phegon.course.entity.Course;
import com.phegon.course.repo.CourseRepository;
import com.phegon.enrollment.entity.Enrollment;
import com.phegon.enrollment.repo.EnrollmentRepository;
import com.phegon.enums.*;
import com.phegon.exceptions.NotFoundException;
import com.phegon.exceptions.PaymentException;
import com.phegon.notification.dto.NotificationDTO;
import com.phegon.notification.service.EmailService;
import com.phegon.response.Response;
import com.phegon.transaction.entity.Transaction;
import com.phegon.transaction.payment.paystack.dto.*;
import com.phegon.transaction.repo.TransactionRepository;
import com.phegon.utils.ReferenceGenerator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;


@Service
@Slf4j
@RequiredArgsConstructor
public class PaystackServiceImpl implements PaystackService {

    private final TransactionRepository transactionRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final EmailService emailService;
    private final UserService userService;
    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;
    private final CourseRepository courseRepository;
    private final CartRepository cartRepository;


    @Value("${paystack.api.secret.key}")
    private String secretKey;

    @Value("${paystack.api.redirect.url}")
    private String redirectUrl;

    @Value("${paystack.api.initialize.url}")
    private String initializeUrl;

    @Value("${paystack.api.verify.url}")
    private String verifyUrl;

    @Value("${paystack.webhook.secret}")
    private String paystackWebhookSecret;



    @Override
    @Transactional
    public Response<String> initiatePayment(List<Long> courseIds,
                                            BigDecimal totalAmount,
                                            PaymentCurrency currency,
                                            String couponCode) {

        log.info("Inside Paystack initiatePayment() for courses: {}", courseIds);


        couponCode = StringUtils.hasText(couponCode) ? couponCode.trim() : null;

        User user = userService.getCurrentLoggedInUser();

        int totalNumberOfCourseEnrolledIn = courseIds.size();

        if (currency == null) {
            currency = PaymentCurrency.NGN;
        }

        List<Course> courses = courseRepository.findAllById(courseIds);

        if (courses.size() != courseIds.size()) {
            throw new NotFoundException("One or more courses not found.");
        }

        if (totalAmount == null || totalAmount.compareTo(BigDecimal.ZERO) <= 0) {
            totalAmount = courses.stream()
                    .map(Course::getPriceNaira)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
        }

        String txRef = ReferenceGenerator.generatePaymentReference();

        String amountInMinorUnits = totalAmount.multiply(new BigDecimal("100")).toBigInteger().toString();

        InitializePaymentRequest request = InitializePaymentRequest.builder()
                .email(user.getEmail())
                .amount(amountInMinorUnits)
                .reference(txRef)
                .callbackUrl(redirectUrl)
                .currency(currency.name())
                .metadata(Map.of(
                        "user_id", user.getId(),
                        "user_email", user.getEmail(),
                        "course_ids", courseIds.stream().map(Object::toString).collect(Collectors.joining(",")),
                        "coupon_code", couponCode != null ? couponCode : ""
                ))
                .build();

        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(secretKey);
        headers.setContentType(MediaType.APPLICATION_JSON);

        HttpEntity<InitializePaymentRequest> entity = new HttpEntity<>(request, headers);

        try {
            ResponseEntity<InitializePaymentResponse> responseEntity = restTemplate.exchange(
                    initializeUrl,
                    HttpMethod.POST,
                    entity,
                    InitializePaymentResponse.class
            );

            if (responseEntity.getStatusCode() == HttpStatus.OK && responseEntity.getBody() != null && responseEntity.getBody().isStatus()) {
                InitializePaymentResponseData paystackData = responseEntity.getBody().getData();

                log.info("PAYSTACK INTIALIZATION RESPONSE: {}", paystackData);

                Transaction transaction = Transaction.builder()
                        .user(user)
                        .txRef(txRef)
                        .amount(totalAmount)
                        .status(PaymentStatus.PENDING)
                        .currency(currency)
                        .paymentGateway(PaymentGateway.PAYSTACK)
                        .couponCode(couponCode)
                        .createdAt(LocalDateTime.now())
                        .updatedAt(LocalDateTime.now())
                        .build();

                Transaction savedTransaction = transactionRepository.save(transaction);

                PaymentCurrency finalCurrency = currency;

                if (totalNumberOfCourseEnrolledIn == 1) {

                    Course firstCourse = courses.getFirst();

                    // 2. Build the Enrollment object using the retrieved course.
                    Enrollment enrollment = Enrollment.builder()
                            .student(user)
                            .course(firstCourse) // Use the 'firstCourse' variable here
                            .transaction(savedTransaction)
                            .enrollmentStatus(EnrollmentStatus.PENDING)
                            .amount(totalAmount)
                            .enrolledAt(LocalDateTime.now())
                            .lastAccessedAt(LocalDateTime.now())
                            .progress(0)
                            .completionStatus(CompletionStatus.NOT_STARTED)
                            .currency(currency)
                            .build();

                    enrollmentRepository.save(enrollment);

                } else {

                    List<Enrollment> enrollments = courses.stream()
                            .map(course -> Enrollment.builder()
                                    .student(user)
                                    .course(course)
                                    .transaction(savedTransaction)
                                    .enrollmentStatus(EnrollmentStatus.PENDING)
                                    .amount(finalCurrency == PaymentCurrency.NGN ? course.getPriceNaira() : course.getPriceUsd())
                                    .enrolledAt(LocalDateTime.now())
                                    .lastAccessedAt(LocalDateTime.now())
                                    .progress(0)
                                    .completionStatus(CompletionStatus.NOT_STARTED)
                                    .currency(finalCurrency)
                                    .build())
                            .collect(Collectors.toList());

                    enrollmentRepository.saveAll(enrollments);
                }


                log.info("Paystack transaction initialized for user {}. Reference: {}. Auth URL: {}",
                        user.getEmail(), txRef, paystackData.getAuthorizationUrl());

                return Response.<String>builder()
                        .statusCode(HttpStatus.OK.value())
                        .message("Payment initialized successfully. Redirect to authorization URL.")
                        .data(paystackData.getAuthorizationUrl())
                        .build();

            } else {
                String errorMessage = (responseEntity.getBody() != null) ? responseEntity.getBody().getMessage() : "Unknown error from Paystack";
                log.error("Failed to initialize Paystack transaction. Status: {}, Message: {}",
                        responseEntity.getStatusCode(), errorMessage);
                throw new PaymentException("Failed to initialize payment: " + errorMessage);
            }
        } catch (HttpClientErrorException e) {
            log.error("HTTP client error during Paystack initialization: {} - {}", e.getStatusCode(), e.getResponseBodyAsString());
            throw new PaymentException("Payment initialization failed due to API error: " + e.getResponseBodyAsString());
        } catch (Exception e) {
            log.error("An unexpected error occurred during Paystack initialization: {}", e.getMessage(), e);
            throw new PaymentException("An unexpected error occurred during payment initialization.");
        }
    }


    @Override
    @Transactional
    public Response<Boolean> verifyPayment(String txRef) {
        log.info("Verifying Paystack transaction with reference: {}", txRef);

        Transaction transaction = transactionRepository.findByTxRef(txRef)
                .orElse(null);

        if (transaction == null) {
            log.error("Transaction with reference {} not found during verification.", txRef);
            return Response.<Boolean>builder()
                    .statusCode(HttpStatus.NOT_FOUND.value())
                    .message("Transaction not found for verification.")
                    .data(false)
                    .build();
        }

        if (transaction.getStatus() == PaymentStatus.SUCCESS) {
            log.info("Transaction {} already verified as SUCCESS. Skipping re-verification.", txRef);
            return Response.<Boolean>builder()
                    .statusCode(HttpStatus.OK.value())
                    .message("Payment verified and successfully Completed.")
                    .data(true)
                    .build();
        }

        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(secretKey);
        HttpEntity<String> entity = new HttpEntity<>(headers);

        try {
            ResponseEntity<VerifyPaymentResponse> responseEntity = restTemplate.exchange(
                    verifyUrl + txRef,
                    HttpMethod.GET,
                    entity,
                    VerifyPaymentResponse.class
            );

            if (responseEntity.getStatusCode() == HttpStatus.OK && responseEntity.getBody() != null && responseEntity.getBody().isStatus()) {

                VerifyPaymentResponseData paystackData = responseEntity.getBody().getData();

                log.info("Response from payment verification from paystack: " + paystackData);

                // Corrected line: Specify scale (2 for currency) and RoundingMode
                BigDecimal verifiedAmountMajorUnit = new BigDecimal(paystackData.getAmount())
                        .divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);


                if (transaction.getAmount().compareTo(verifiedAmountMajorUnit) != 0 || !transaction.getCurrency().name().equalsIgnoreCase(paystackData.getCurrency())) {
                    log.error("Amount or currency mismatch for transaction {}. Expected {} {}, Got {} {}",
                            txRef, transaction.getAmount(), transaction.getCurrency(), verifiedAmountMajorUnit, paystackData.getCurrency());
                    updateTransactionAndEnrollments(txRef, PaymentStatus.FAILED, paystackData.getChannel(), paystackData.getId().toString());
                    return Response.<Boolean>builder()
                            .statusCode(HttpStatus.BAD_REQUEST.value())
                            .message("Payment verification failed: Amount or currency mismatch.")
                            .data(false)
                            .build();
                }

                PaymentStatus newStatus = mapPaystackStatusToPaymentStatus(paystackData.getStatus()); // Use the new helper method
                updateTransactionAndEnrollments(txRef, newStatus, paystackData.getChannel(), paystackData.getId().toString());

                if (newStatus == PaymentStatus.SUCCESS) {
                    return Response.<Boolean>builder()
                            .statusCode(HttpStatus.OK.value())
                            .message("Payment verified and enrollments completed.")
                            .data(true)
                            .build();
                } else {
                    return Response.<Boolean>builder()
                            .statusCode(HttpStatus.BAD_REQUEST.value())
                            .message("Payment verification completed, but transaction was not successful: " + paystackData.getStatus())
                            .data(false)
                            .build();
                }

            } else {
                String errorMessage = (responseEntity.getBody() != null) ? responseEntity.getBody().getMessage() : "Unknown error from Paystack verification";
                log.error("Failed to verify Paystack transaction {}. Status: {}, Message: {}",
                        txRef, responseEntity.getStatusCode(), errorMessage);
                if (transaction.getStatus() == PaymentStatus.PENDING) {
                    updateTransactionAndEnrollments(txRef, PaymentStatus.FAILED, "unknown", null);
                }
                return Response.<Boolean>builder()
                        .statusCode(HttpStatus.BAD_REQUEST.value())
                        .message("Payment verification failed: " + errorMessage)
                        .data(false)
                        .build();
            }

        } catch (HttpClientErrorException e) {
            log.error("HTTP client error during Paystack verification for {}: {} - {}", txRef, e.getStatusCode(), e.getResponseBodyAsString());
            if (transaction.getStatus() == PaymentStatus.PENDING) {
                updateTransactionAndEnrollments(txRef, PaymentStatus.FAILED, "api_error", null);
            }
            return Response.<Boolean>builder()
                    .statusCode(HttpStatus.INTERNAL_SERVER_ERROR.value())
                    .message("Payment verification failed due to API error: " + e.getResponseBodyAsString())
                    .data(false)
                    .build();
        } catch (Exception e) {
            log.error("An unexpected error occurred during Paystack verification for {}: {}", txRef, e.getMessage(), e);
            if (transaction.getStatus() == PaymentStatus.PENDING) {
                updateTransactionAndEnrollments(txRef, PaymentStatus.FAILED, "unexpected_error", null);
            }
            return Response.<Boolean>builder()
                    .statusCode(HttpStatus.INTERNAL_SERVER_ERROR.value())
                    .message("An unexpected error occurred during payment verification.")
                    .data(false)
                    .build();
        }
    }


    @Override
    @Transactional
    public void handleWebhookNotification(String payload, Map<String, String> headers) {
        log.info("Received Paystack Webhook Notification.");
        log.info("Headers coming in: {}", headers);
        log.info("Payload coming in: {}", payload);

        String paystackSignature = headers.get("x-paystack-signature");
        if (paystackSignature == null || paystackWebhookSecret == null) {
            log.error("Webhook received without X-Paystack-Signature header or webhook secret not configured.");
            throw new SecurityException("Webhook signature missing or secret not configured.");
        }

        try {
            String computedSignature = hmacSha512(paystackWebhookSecret, payload);
            if (!computedSignature.equals(paystackSignature)) {
                log.error("Webhook signature mismatch. Potential tampering detected.");
                throw new SecurityException("Webhook signature verification failed.");
            }
        } catch (Exception e) {
            log.error("Error computing webhook signature: {}", e.getMessage(), e);
            throw new SecurityException("Webhook signature verification failed.", e);
        }

        PaystackWebhookEvent event;
        try {
            event = objectMapper.readValue(payload, PaystackWebhookEvent.class);
            log.info("Parsed webhook event: {}", event.getEvent());
        } catch (Exception e) {
            log.error("Error parsing Paystack webhook payload: {}", e.getMessage(), e);
            throw new IllegalArgumentException("Invalid webhook payload.", e);
        }

        String txRef = event.getData().getReference();

        if (txRef == null || txRef.isEmpty()) {
            log.warn("Webhook event for unknown transaction (missing reference). Event: {}", event.getEvent());
            return;
        }

        try {
            Response<Boolean> verificationResponse = verifyPayment(txRef);
            if (!verificationResponse.getData()) {
                log.warn("Webhook triggered verification for {} but it was not successful: {}", txRef, verificationResponse.getMessage());
            } else {
                log.info("Webhook triggered successful verification for {}.", txRef);
            }
        } catch (Exception e) {
            log.error("Error during webhook-triggered verification for {}: {}", txRef, e.getMessage());
        }
    }


    @Transactional
    public void updateTransactionAndEnrollments(String txRef, PaymentStatus paystackDetectedStatus, String paymentMethod, String paystackTransactionId) {

        Transaction transaction = transactionRepository.findByTxRef(txRef)
                .orElse(null);

        if (transaction == null) {
            log.warn("Transaction with reference {} not found during update. This may indicate an issue.", txRef);
            return;
        }

        if (transaction.getStatus() == PaymentStatus.SUCCESS && paystackDetectedStatus != PaymentStatus.SUCCESS) {
            log.info("Transaction {} is already SUCCESS. Not downgrading status to {}.", txRef, paystackDetectedStatus);
            return;
        }

        transaction.setStatus(paystackDetectedStatus);
        transaction.setPaymentMethod(paymentMethod);
        transaction.setTransactionId(paystackTransactionId);
        transaction.setUpdatedAt(LocalDateTime.now());
        transactionRepository.save(transaction);

        List<Enrollment> enrollments = enrollmentRepository.findByTransaction(transaction);

        int numberOfEnrollments = enrollments.size();

        if (paystackDetectedStatus == PaymentStatus.SUCCESS) {
            // 1. First update all enrollments
            enrollments.forEach(enrollment -> {
                enrollment.setEnrollmentStatus(EnrollmentStatus.COMPLETED);
                enrollment.setCompletionStatus(CompletionStatus.IN_PROGRESS);
                enrollment.setEnrolledAt(LocalDateTime.now());
                enrollment.setLastAccessedAt(LocalDateTime.now());
                enrollment.setProgress(0);
                enrollmentRepository.save(enrollment);

                // Increment total enrollments for the course
                Course course = enrollment.getCourse();
                course.setTotalEnrollments(course.getTotalEnrollments() != null ?
                        course.getTotalEnrollments() + 1 : 1);
                courseRepository.save(course);


                //SEND ENROLEMENT EMAIL
            });
            log.info("Enrollments updated to COMPLETED for transaction {} and user {}", txRef, transaction.getUser().getEmail());

            // 2. Send payment success email (receipt)
            sendPaymentSuccessEmail(transaction, enrollments, numberOfEnrollments);

            // 3. Send enrollment confirmation emails (one per course)
            enrollments.forEach(enrollment -> {
                sendEnrollmentEmail(enrollment.getStudent(), enrollment.getCourse());
            });

            enrollments.forEach(enrollment -> {
                sendEnrollmentEmail2(enrollment.getStudent(), enrollment.getCourse());
            });

            Optional<Cart> cart = cartRepository.findByUser(transaction.getUser());

            if(cart.isPresent()){
                cart.get().getCourses().clear();
                cartRepository.save(cart.get());
            }

        } else if (paystackDetectedStatus == PaymentStatus.FAILED || paystackDetectedStatus == PaymentStatus.ABANDONED || paystackDetectedStatus == PaymentStatus.CANCELLED) {
            log.warn("Transaction {} status updated to {}. Sending failure email.", txRef, paystackDetectedStatus);
            sendPaymentFailedEmail(transaction, enrollments, numberOfEnrollments);
        }
    }

    /**
     * Sends a payment success email to the user.
     * The email content adapts based on whether a single course or multiple courses were purchased.
     * Uses a single template for all currencies by passing the currency symbol.
     *
     * @param transaction         The transaction object.
     * @param enrollments         List of enrollments associated with the transaction.
     * @param numberOfEnrollments The count of enrollments.
     */
    private void sendPaymentSuccessEmail(Transaction transaction, List<Enrollment> enrollments, int numberOfEnrollments) {
        Map<String, Object> templateVariables = new HashMap<>();
        templateVariables.put("name", transaction.getUser().getFirstName());
        templateVariables.put("transactionId", transaction.getTxRef());
        templateVariables.put("paymentDate", LocalDateTime.now());
        templateVariables.put("totalAmount", transaction.getAmount()); // Always show total amount

        // Determine currency symbol based on transaction currency
        String currencySymbol = switch (transaction.getCurrency()) {
            case NGN -> "₦";
            case USD -> "$";
            case EUR -> "€";
            // Add other currencies as needed
            default -> ""; // Fallback for unknown currency
        };
        templateVariables.put("currencySymbol", currencySymbol);

        if (numberOfEnrollments == 1) {
            // For a single course, show its title and the specific amount paid for it
            Enrollment singleEnrollment = enrollments.getFirst(); // Assuming list won't be empty if count is 1
            templateVariables.put("courses", Collections.singletonList(
                    Map.of(
                            "title", singleEnrollment.getCourse().getTitle(),
                            "price", singleEnrollment.getAmount() // Use the actual amount paid
                    )
            ));
            templateVariables.put("messageDetail", "Your payment for the course below has been successfully processed."); // Custom message
        } else {
            // For multiple courses, just list titles, the total amount is already handled above
            templateVariables.put("courses", enrollments.stream()
                    .map(e -> Map.of("title", e.getCourse().getTitle())) // No 'price' for individual courses in this scenario
                    .collect(Collectors.toList()));
            templateVariables.put("messageDetail", "Your payment for the courses below has been successfully processed."); // Custom message
        }

        NotificationDTO paymentEmail = NotificationDTO.builder()
                .recipient(transaction.getUser().getEmail())
                .subject("Payment Successful - Receipt #" + transaction.getTxRef())
                .templateName("email/payment-success") // Unified template name
                .templateVariables(templateVariables)
                .build();
        emailService.sendEmail(paymentEmail);
    }

    /**
     * Sends a payment failed email to the user.
     * The email content adapts based on whether a single course or multiple courses were part of the failed transaction.
     * Uses a single template and passes the currency symbol if an expected amount is displayed.
     *
     * @param transaction         The transaction object.
     * @param enrollments         List of enrollments associated with the transaction.
     * @param numberOfEnrollments The count of enrollments.
     */
    private void sendPaymentFailedEmail(Transaction transaction, List<Enrollment> enrollments, int numberOfEnrollments) {

        Map<String, Object> templateVariables = new HashMap<>();
        templateVariables.put("name", transaction.getUser().getFirstName());
        templateVariables.put("transactionId", transaction.getTxRef());

        // Determine currency symbol for failed email too, if amounts are shown
        String currencySymbol = switch (transaction.getCurrency()) {
            case NGN -> "₦";
            case USD -> "$";
            case EUR -> "€";
            default -> "";
        };
        templateVariables.put("currencySymbol", currencySymbol);

        if (numberOfEnrollments == 1) {

            Enrollment singleEnrollment = enrollments.getFirst();
            templateVariables.put("courses", Collections.singletonList(
                    Map.of(
                            "title", singleEnrollment.getCourse().getTitle(),
                            "amountExpected", transaction.getAmount() // Show expected amount for failed single course
                    )
            ));
            templateVariables.put("messageDetail", "We regret to inform you that the payment for the course below could not be completed.");
        } else {

            templateVariables.put("courses", enrollments.stream()
                    .map(e -> Map.of("title", e.getCourse().getTitle()))
                    .collect(Collectors.toList()));
            templateVariables.put("messageDetail", "We regret to inform you that the payment for the courses below could not be completed.");
        }

        NotificationDTO paymentEmail = NotificationDTO.builder()
                .recipient(transaction.getUser().getEmail())
                .subject("Payment Failed for Your Course Enrollment")
                .templateName("email/payment-failed") // Assuming this is your separate failure template
                .templateVariables(templateVariables)
                .build();
        emailService.sendEmail(paymentEmail);
    }


    private void sendEnrollmentEmail2(User student, Course course) {
        Map<String, Object> templateVariables = new HashMap<>();
        templateVariables.put("name", student.getFirstName());
        templateVariables.put("courseTitle", course.getTitle());
        templateVariables.put("subtitle", course.getSubtitle());

        NotificationDTO enrollmentEmail = NotificationDTO.builder()
                .recipient(student.getEmail())
                .subject("You're enrolled in 2nd " + course.getTitle())
                .templateName("email/enrollment-success")
                .templateVariables(templateVariables)
                .build();

        emailService.sendEmail(enrollmentEmail);
    }




    private void sendEnrollmentEmail(User student, Course course) {
        Map<String, Object> templateVariables = new HashMap<>();
        templateVariables.put("name", student.getFirstName());

        // Create a list of courses and add the single course to it
        // The map inside the list should contain keys that match the properties you access in the template (e.g., 'title', 'description', 'id')
        List<Map<String, String>> coursesForTemplate = new ArrayList<>();
        coursesForTemplate.add(Map.of(
                "title", course.getTitle(),
                "subtitle", course.getSubtitle(),
                "id", course.getId().toString() // Assuming course.getId() returns a UUID or similar, convert to String
        ));
        templateVariables.put("courses", coursesForTemplate);

        NotificationDTO enrollmentEmail = NotificationDTO.builder()
                .recipient(student.getEmail())
                .subject("You're enrolled in " + course.getTitle())
                .templateName("email/enrollment-success")
                .templateVariables(templateVariables)
                .build();

        emailService.sendEmail(enrollmentEmail);
    }


    private PaymentStatus mapPaystackStatusToPaymentStatus(String paystackStatus) {
        if (paystackStatus == null) {
            return PaymentStatus.PENDING;
        }
        return switch (paystackStatus.toLowerCase()) {
            case "success" -> PaymentStatus.SUCCESS;
            case "failed" -> PaymentStatus.FAILED;
            case "abandoned" -> PaymentStatus.ABANDONED;
            case "reversed", "cancelled" -> PaymentStatus.CANCELLED;
            default -> PaymentStatus.PENDING;
        };
    }

    private String hmacSha512(String key, String data) throws Exception {
        javax.crypto.Mac sha512Hmac = javax.crypto.Mac.getInstance("HmacSHA512");
        javax.crypto.spec.SecretKeySpec keySpec = new javax.crypto.spec.SecretKeySpec(key.getBytes(), "HmacSHA512");
        sha512Hmac.init(keySpec);
        byte[] macData = sha512Hmac.doFinal(data.getBytes());
        return bytesToHex(macData);
    }

    private String bytesToHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }


}