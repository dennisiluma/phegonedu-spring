//package com.phegonedu.transaction.payment.flutterwave.service;
//
//
//import com.phegonedu.auth_user.entity.User;
//import com.phegonedu.course.entity.Course;
//import com.phegonedu.enrollment.entity.Enrollment;
//import com.phegonedu.enrollment.repo.EnrollmentRepository;
//import com.phegonedu.enums.*;
//import com.phegonedu.exceptions.NotFoundException;
//import com.phegonedu.notification.dto.NotificationDTO;
//import com.phegonedu.notification.service.EmailService;
//import com.phegonedu.transaction.entity.Transaction;
//import com.phegonedu.transaction.repo.TransactionRepository;
//import com.phegonedu.response.Response;
//import lombok.RequiredArgsConstructor;
//import lombok.extern.slf4j.Slf4j;
//import org.springframework.http.HttpStatus;
//import org.springframework.stereotype.Service;
//import org.springframework.transaction.annotation.Transactional;
//
//import java.math.BigDecimal;
//import java.time.LocalDateTime;
//import java.util.HashMap;
//import java.util.List;
//import java.util.Map;
//import java.util.stream.Collectors;
//
//
//@Service
//@Slf4j
//@RequiredArgsConstructor
//public class PaymentServiceImpl implements PaymentService {
//
//
//    private final TransactionRepository transactionRepository;
//    private final EnrollmentRepository enrollmentRepository;
//    private final EmailService emailService;
//
//
//    @Override
//    @Transactional
//    public Response<String> initiatePayment(User user, List<Course> courses, PaymentCurrency currency) {
//
//        log.info("inside initiatePayment()");
//        // Calculate total amount
//        BigDecimal totalAmount = courses.stream()
//                .map(Course::getPriceNaira)
//                .reduce(BigDecimal.ZERO, BigDecimal::add);
//
//        // Generate transaction IDs
//        String transactionId = "txn_" + System.currentTimeMillis();
//        String txRef = "ref_" + System.currentTimeMillis();
//
//        // Create and save transaction first
//        Transaction transaction = Transaction.builder()
//                .user(user)
//                .transactionId(transactionId)
//                .txRef(txRef)
//                .amount(totalAmount)
//                .status(PaymentStatus.PENDING)
//                .currency(currency)
//                .createdAt(LocalDateTime.now())
//                .updatedAt(LocalDateTime.now())
//                .paymentGateway(PaymentGateway.FLUTTERWAVE)
//                .build();
//
//        Transaction savedTransaction = transaction = transactionRepository.save(transaction);
//
//        // Create enrollments and associate with the transaction
//        List<Enrollment> enrollments = courses.stream()
//                .map(course -> Enrollment.builder()
//                        .student(user)
//                        .course(course)
//                        .transaction(savedTransaction) // This is the critical link
//                        .enrollmentStatus(EnrollmentStatus.PENDING)
//                        .amountPaid(course.getPriceNaira())
//                        .build())
//                .collect(Collectors.toList());
//
//        enrollmentRepository.saveAll(enrollments);
//
//        String paymentUrl = "https://payment-gateway.example.com/pay?tx_ref=" + txRef;
//
//        return Response.<String>builder()
//                .statusCode(HttpStatus.OK.value())
//                .message("Payment initialized successfully")
//                .data(paymentUrl)
//                .build();
//    }
//
//
//    @Override
//    @Transactional
//    public Response<Boolean> verifyPayment(Long transactionId, String txRef) {
//        // Find transaction with its enrollments
//        Transaction transaction = transactionRepository.findById(transactionId)
//                .orElseThrow(() -> new NotFoundException("Transaction not found"));
//
//        // Verify with payment gateway (mock implementation)
//        boolean paymentSuccess = true;
//
//        if (paymentSuccess) {
//            // Update transaction
//            transaction.setStatus(PaymentStatus.SUCCESS);
//            transaction.setPaymentMethod("card");
//            transaction.setUpdatedAt(LocalDateTime.now());
//            transaction = transactionRepository.save(transaction);
//
//            // Get all enrollments for this transaction using repository method
//            List<Enrollment> enrollments = enrollmentRepository.findByTransactionId(transactionId);
//
//            // Get all paid courses
//            List<Course> paidCourses = enrollments.stream()
//                    .map(Enrollment::getCourse)
//                    .toList();
//
//            // Update each enrollment
//            enrollments.forEach(enrollment -> {
//                enrollment.setEnrollmentStatus(EnrollmentStatus.COMPLETED);
//                enrollment.setCompletionStatus(CompletionStatus.IN_PROGRESS);
//                enrollment.setEnrolledAt(LocalDateTime.now());
//                enrollmentRepository.save(enrollment);
//            });
//
//            log.info("User {} successfully paid for courses: {}",
//                    transaction.getUser().getEmail(),
//                    paidCourses.stream()
//                            .map(Course::getTitle)
//                            .collect(Collectors.joining(", ")));
//
//            // Prepare email template variables
//            Map<String, Object> templateVariables = new HashMap<>();
//            templateVariables.put("name", transaction.getUser().getFirstName());
//            templateVariables.put("transactionId", transactionId);
//            templateVariables.put("paymentDate", LocalDateTime.now());
//            templateVariables.put("courses", paidCourses.stream()
//                    .map(c -> Map.of(
//                            "title", c.getTitle(),
//                            "price", c.getPriceNaira()
//                    ))
//                    .collect(Collectors.toList()));
//            templateVariables.put("totalAmount", transaction.getAmount());
//
//            NotificationDTO paymentEmail = NotificationDTO.builder()
//                    .recipient(transaction.getUser().getEmail())
//                    .subject("Payment Successful - Receipt #" + transactionId)
//                    .templateName("email/payment-success-naira")
//                    .templateVariables(templateVariables)
//                    .build();
//
//            emailService.sendEmail(paymentEmail);
//
//            return Response.<Boolean>builder()
//                    .statusCode(HttpStatus.OK.value())
//                    .message("Payment verified and enrollments completed for " + paidCourses.size() + " courses")
//                    .data(true)
//                    .build();
//        } else {
//            transaction.setStatus(PaymentStatus.FAILED);
//            transaction.setUpdatedAt(LocalDateTime.now());
//            transactionRepository.save(transaction);
//
//            // Get enrollments even for failed payment to notify user
//            List<Enrollment> enrollments = enrollmentRepository.findByTransactionId(transactionId);
//
//            // Send payment failed email
//            Map<String, Object> templateVariables = new HashMap<>();
//            templateVariables.put("name", transaction.getUser().getFirstName());
//            templateVariables.put("courses", enrollments.stream()
//                    .map(e -> Map.of("title", e.getCourse().getTitle()))
//                    .collect(Collectors.toList()));
//
//            NotificationDTO paymentEmail = NotificationDTO.builder()
//                    .recipient(transaction.getUser().getEmail())
//                    .subject("Payment Failed for Your Course Enrollment")
//                    .templateName("email/payment-failed")
//                    .templateVariables(templateVariables)
//                    .build();
//
//            emailService.sendEmail(paymentEmail);
//
//            return Response.<Boolean>builder()
//                    .statusCode(HttpStatus.OK.value())
//                    .message("Payment verification failed")
//                    .data(false)
//                    .build();
//        }
//    }
//
//
//    @Override
//    public void handleWebhookNotification() {
//        // Implementation would parse webhook data from payment gateway
//        // and call verifyPayment with the appropriate transaction details
////        @Override
////        public void handleWebhookNotification(PaymentWebhookPayload payload) {
////            // Verify the webhook signature (important for security!)
////
////            // Extract transaction reference from payload
////            String txRef = payload.getTransactionReference();
////
////            // Find transaction by reference
////            Transaction transaction = transactionRepository.findByTxRef(txRef)
////                    .orElseThrow(() -> new NotFoundException("Transaction not found"));
////
////            // Verify payment status from webhook
////            if (payload.isPaymentSuccessful()) {
////                verifyPayment(transaction.getId(), txRef);
////
////                // Optional: Send enrollment confirmation email
////                sendEnrollmentConfirmation(transaction.getUser(),
////                        getPaidCoursesFromTransaction(transaction.getId()));
////            } else {
////                transaction.setStatus(PaymentStatus.FAILED);
////                transactionRepository.save(transaction);
////            }
////        }
//    }
//}