package com.phegonedu.transaction.repo;

import com.phegonedu.enums.PaymentStatus;
import com.phegonedu.transaction.entity.Transaction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface TransactionRepository extends JpaRepository<Transaction, Long> {

    Optional<Transaction> findByTxRef(String txRef);

    Optional<Transaction> findByTransactionId(String transactionId);

    List<Transaction> findByUser_IdAndStatus(Long userId, PaymentStatus status);

    boolean existsByTransactionIdAndTxRefAndStatus(String transactionId, String txRef, PaymentStatus status);

    @Query("SELECT t FROM Transaction t " +
            "WHERE (:couponCode IS NULL OR t.couponCode = :couponCode)")
    List<Transaction> findByCouponCode(@Param("couponCode") String couponCode);

}