package com.phegon.enrollment.repo;

import com.phegon.auth_user.entity.User;
import com.phegon.course.entity.Course;
import com.phegon.enrollment.entity.Enrollment;
import com.phegon.enums.EnrollmentStatus;
import com.phegon.transaction.entity.Transaction;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface EnrollmentRepository extends JpaRepository<Enrollment, Long> {

    @Query("SELECT e FROM Enrollment e WHERE e.student.id = :userId AND e.enrollmentStatus = :enrollmentStatus ORDER BY e.id DESC")
    Page<Enrollment> findByStudentIdAndEnrollmentStatus(
            @Param("userId") Long userId,
            @Param("enrollmentStatus") EnrollmentStatus enrollmentStatus,
            Pageable pageable
    );

    boolean existsByStudentAndCourseAndEnrollmentStatus(User student, Course course, EnrollmentStatus enrollmentStatus);

    Optional<Enrollment> findByStudentAndCourseId(User student, Long courseId);

    List<Enrollment> findByTransaction(Transaction transaction);

    @Query("SELECT e FROM Enrollment e JOIN FETCH e.transaction t " +
            "WHERE (:couponCode IS NULL OR t.couponCode = :couponCode)")
    List<Enrollment> findByTransaction_CouponCode(@Param("couponCode") String couponCode);

}
