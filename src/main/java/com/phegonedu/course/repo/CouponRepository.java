package com.phegonedu.course.repo;

import com.phegonedu.auth_user.entity.User;
import com.phegonedu.course.dto.CouponSalesSummary;
import com.phegonedu.course.entity.Coupon;
import com.phegonedu.course.entity.Course;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface CouponRepository extends JpaRepository<Coupon, Long> {

    Optional<Coupon> findByCode(String code);

    // CRITICAL CHANGE: Find coupons where the applicableCourse's instructor is the given user
    Page<Coupon> findByApplicableCourse_Instructor(User instructor, Pageable pageable);

    // Optional: Find coupons by instructor (could be useful for admin to see all instructor-specific coupons)
    List<Coupon> findByApplicableCourse_Instructor(User instructor);

    // New method to check if a coupon code already exists for a specific course
    Optional<Coupon> findByCodeAndApplicableCourse(String code, Course applicableCourse);


    @Query("SELECT NEW com.phegonedu.course.dto.CouponSalesSummary(" +
            "c.code, " +                                                                               // String
            "c.applicableCourse.title, " +                                                             // String
            "c.discountPercentage, " +                                                                 // BigDecimal (already BigDecimal in entity, no cast needed)
            "CAST(c.isActive AS java.lang.Boolean), " +                                                // Boolean (explicitly cast)
            "c.expirationDate, " +                                                                     // LocalDateTime
            "CAST(COUNT(t.id) AS java.lang.Long), " +                                                  // Long (explicitly cast)
            // Explicitly cast SUM to BigDecimal
            "COALESCE(CAST(SUM(CASE WHEN t.status = 'SUCCESS' THEN e.amount ELSE 0 END) AS java.math.BigDecimal), CAST(0 AS java.math.BigDecimal)), " +
            // Explicitly cast SUM to BigDecimal before division
            "COALESCE(CAST(SUM(CASE WHEN t.status = 'SUCCESS' THEN e.amount ELSE 0 END) AS java.math.BigDecimal), CAST(0 AS java.math.BigDecimal)) / CAST(2.0 AS java.math.BigDecimal) " +
            ") " +
            "FROM Coupon c " +
            "LEFT JOIN Transaction t ON t.couponCode = c.code " +
            "LEFT JOIN Enrollment e ON e.transaction = t " +
            "WHERE c.isActive = true " +
            "GROUP BY c.code, c.applicableCourse.title, c.discountPercentage, c.isActive, c.expirationDate " +
            "ORDER BY COALESCE(SUM(CASE WHEN t.status = 'SUCCESS' THEN e.amount ELSE 0 END), 0) DESC")
    Page<CouponSalesSummary> findAllActiveCouponsWithSalesData(Pageable pageable);


}