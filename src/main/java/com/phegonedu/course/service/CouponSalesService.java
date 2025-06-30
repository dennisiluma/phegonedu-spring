package com.phegonedu.course.service;

import com.phegonedu.course.dto.CouponDTO;
import com.phegonedu.course.dto.CouponSalesReport;
import com.phegonedu.course.dto.CouponSalesSummary;
import com.phegonedu.course.dto.CourseDTO;
import com.phegonedu.course.entity.Coupon;
import com.phegonedu.course.repo.CouponRepository;
import com.phegonedu.enrollment.dto.EnrollmentDTO;
import com.phegonedu.enrollment.entity.Enrollment;
import com.phegonedu.enrollment.repo.EnrollmentRepository;
import com.phegonedu.enums.PaymentStatus;
import com.phegonedu.exceptions.BadRequestException;
import com.phegonedu.exceptions.NotFoundException;
import com.phegonedu.response.Response;
import com.phegonedu.transaction.dto.TransactionDTO;
import com.phegonedu.transaction.entity.Transaction;
import com.phegonedu.transaction.repo.TransactionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class CouponSalesService {

    private final CouponRepository couponRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final TransactionRepository transactionRepository;
    private final ModelMapper modelMapper;


    @Transactional(readOnly = true)
    public Response<CouponSalesReport> getSalesByCouponCode(String couponCode) {

        if (!StringUtils.hasText(couponCode)) {
            throw new BadRequestException("Coupon code cannot be empty");
        }

        Coupon coupon = couponRepository.findByCode(couponCode)
                .orElseThrow(() -> new NotFoundException("Coupon not found with code: " + couponCode));

        List<Enrollment> couponEnrollments = enrollmentRepository.findByTransaction_CouponCode(couponCode);
        List<Transaction> couponTransactions = transactionRepository.findByCouponCode(couponCode);


        CouponDTO couponDTO = modelMapper.map(coupon, CouponDTO.class);

        //convert % to string readable
        couponDTO.setDiscountPercentageString(couponDTO.getDiscountPercentage().multiply(BigDecimal.valueOf(100)) + "%");


        // MODIFIED: Custom mapping for EnrollmentDTO and CourseDTO within it
        List<EnrollmentDTO> enrollmentDTOs = couponEnrollments.stream()
                .map(enrollment -> {
                    EnrollmentDTO enrollmentDTO = new EnrollmentDTO();
                    // Set only amount and enrollmentStatus for EnrollmentDTO
                    enrollmentDTO.setAmount(enrollment.getAmount());
                    enrollmentDTO.setEnrollmentStatus(enrollment.getEnrollmentStatus());

                    // Custom mapping for CourseDTO within EnrollmentDTO
                    if (enrollment.getCourse() != null) {
                        CourseDTO courseDTO = new CourseDTO();
                        // Set only the requested fields for CourseDTO
                        courseDTO.setTitle(enrollment.getCourse().getTitle());
                        courseDTO.setPriceUsd(enrollment.getCourse().getPriceUsd());
                        courseDTO.setPriceNaira(enrollment.getCourse().getPriceNaira());
                        courseDTO.setCoverImageUrl(enrollment.getCourse().getCoverImageUrl());
                        courseDTO.setInstructorName(enrollment.getCourse().getInstructorName());
                        courseDTO.setInstructorId(enrollment.getCourse().getInstructor().getId()); // Include instructorId

                        enrollmentDTO.setCourse(courseDTO);
                    }
                    return enrollmentDTO;
                })
                .toList();

        List<TransactionDTO> transactionDTOs = couponTransactions.stream()
                .map(transaction -> modelMapper.map(transaction, TransactionDTO.class))
                .collect(Collectors.toList());

        long totalTransactions = couponTransactions.size();
        long totalEnrollments = couponEnrollments.size();
        BigDecimal totalRevenue = couponTransactions.stream()
                .filter(t -> t.getStatus() == PaymentStatus.SUCCESS)
                .map(Transaction::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        CouponSalesReport report = CouponSalesReport.builder()
                .coupon(couponDTO)
                .totalTransactions(totalTransactions)
                .totalEnrollments(totalEnrollments)
                .totalRevenue(totalRevenue)
                .transactions(transactionDTOs)
                .enrollments(enrollmentDTOs)
                .build();

        return Response.<CouponSalesReport>builder()
                .statusCode(HttpStatus.OK.value())
                .message("Coupon sales report retrieved successfully")
                .data(report)
                .build();
    }


    @Transactional(readOnly = true)
    public Response<Page<CouponSalesSummary>> getCouponSalesSummary(int page, int size) {

        log.info("Inside getCouponSalesSummary()");

        // Validate inputs
        if (page < 0) throw new BadRequestException("Page number cannot be negative");
        if (size < 1 || size > 100) throw new BadRequestException("Page size must be between 1 and 100");

        // Create pageable without explicit sorting here, as the @Query handles it
        Pageable pageable = PageRequest.of(page, size); // Removed Sort.by

        // Get data directly from repository
        Page<CouponSalesSummary> result = couponRepository.findAllActiveCouponsWithSalesData(pageable);

        return Response.<Page<CouponSalesSummary>>builder()
                .statusCode(HttpStatus.OK.value())
                .message("Coupon sales summary retrieved successfully")
                .data(result)
                .build();
    }


}