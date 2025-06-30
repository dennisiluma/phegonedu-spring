//package com.phegonedu.transaction.payment.flutterwave.service;
//
//import com.phegonedu.auth_user.entity.User;
//import com.phegonedu.course.entity.Course;
//import com.phegonedu.enums.PaymentCurrency;
//import com.phegonedu.response.Response;
//
//import java.util.List;
//
//public interface PaymentService {
//    Response<String> initiatePayment(User user, List<Course> courses, PaymentCurrency currency);
//
//    void handleWebhookNotification();
//
//    Response<Boolean> verifyPayment(Long transactionId, String txRef);
//}