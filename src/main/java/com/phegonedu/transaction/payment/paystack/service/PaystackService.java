package com.phegonedu.transaction.payment.paystack.service;

import com.phegonedu.enums.PaymentCurrency;
import com.phegonedu.response.Response;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public interface PaystackService {

    Response<String> initiatePayment(List<Long> courseIds, BigDecimal totalAmount, PaymentCurrency currency,String couponCode);

    Response<Boolean> verifyPayment(String txRef);

    void handleWebhookNotification(String payload, Map<String, String> headers);

}
