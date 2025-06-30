package com.phegonedu.transaction.entity;

import com.phegonedu.auth_user.entity.User;
import com.phegonedu.enrollment.entity.Enrollment;
import com.phegonedu.enums.PaymentCurrency;
import com.phegonedu.enums.PaymentGateway;
import com.phegonedu.enums.PaymentStatus;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Entity
@Table(name = "transactions")
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class Transaction {


    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "user_id")
    private User user;

    private String transactionId;

    @Column(unique = true)
    private String txRef;

    private BigDecimal amount;
    private String paymentMethod;

    @Column(nullable = true)
    private String couponCode;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private PaymentStatus status;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private PaymentCurrency currency;


    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private PaymentGateway paymentGateway;

    @OneToMany(mappedBy = "transaction")
    private List<Enrollment> enrollments;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;


}