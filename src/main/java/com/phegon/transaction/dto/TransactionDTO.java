package com.phegon.transaction.dto;

import com.phegon.enums.PaymentCurrency;
import com.phegon.enums.PaymentGateway;
import com.phegon.enums.PaymentStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class TransactionDTO {

    private String id;

    //private UserDTO user;

    private Long userId;

    private String transactionId;

    private String txRef;
    private BigDecimal amount;
    private String paymentMethod;


    private String couponCode; // Add this field

    private PaymentStatus status; // Success, Failed, Pending

    private PaymentCurrency currency;

    private PaymentGateway paymentGateway;

//    private List<EnrollmentDTO> enrollments;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

}