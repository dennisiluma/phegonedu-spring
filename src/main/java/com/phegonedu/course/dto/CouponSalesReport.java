package com.phegonedu.course.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.phegonedu.enrollment.dto.EnrollmentDTO;
import com.phegonedu.transaction.dto.TransactionDTO;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class CouponSalesReport {

    private CouponDTO coupon;
    private Long totalTransactions;
    private Long totalEnrollments;
    private BigDecimal totalRevenue;
    private List<TransactionDTO> transactions;
    private List<EnrollmentDTO> enrollments;
}