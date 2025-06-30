package com.phegonedu.auth_user.repo;

import com.phegonedu.auth_user.entity.PasswordResetCode;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Optional;

public interface PasswordResetCodeRepository extends JpaRepository<PasswordResetCode, Long> {

    Optional<PasswordResetCode> findByCode(String code);

    Optional<PasswordResetCode> findByUserId(Long userId);

    void deleteByUserId(Long userId);


    @Modifying
    @Query("DELETE FROM PasswordResetCode p WHERE p.expiryDate < :now")
    void deleteAllExpiredSince(@Param("now") LocalDateTime now);
}