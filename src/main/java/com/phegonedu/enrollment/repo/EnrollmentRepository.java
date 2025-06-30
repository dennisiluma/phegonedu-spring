package com.phegonedu.enrollment.repo;

import com.phegonedu.auth_user.entity.User;
import com.phegonedu.course.entity.Course;
import com.phegonedu.enrollment.entity.Enrollment;
import com.phegonedu.enums.EnrollmentStatus;
import com.phegonedu.transaction.entity.Transaction;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface EnrollmentRepository extends JpaRepository<Enrollment, Long> {


    @Query("SELECT e FROM Enrollment e WHERE e.student.id = :userId ORDER BY e.id DESC")
    Page<Enrollment> findByStudentId(@Param("userId") Long userId, Pageable pageable);

    @Query("SELECT e FROM Enrollment e WHERE e.student.id = :userId AND e.enrollmentStatus = :enrollmentStatus ORDER BY e.id DESC")
    Page<Enrollment> findByStudentIdAndEnrollmentStatus(
            @Param("userId") Long userId,
            @Param("enrollmentStatus") EnrollmentStatus enrollmentStatus,
            Pageable pageable
    );

    // Custom query method to check if a user is already enrolled successfully in a course

    boolean existsByStudentAndCourseAndEnrollmentStatus(User student, Course course, EnrollmentStatus enrollmentStatus);

    //    Page<Enrollment> findByStudentId(Long studentId, Pageable pageable);
    Optional<Enrollment> findByStudentAndCourseId(User student, Long courseId);


    List<Enrollment> findByTransactionId(Long transactionId);


    Optional<Enrollment> findByStudentIdAndCourseId(Long studentId, Long courseId);


    List<Enrollment> findByTransaction(Transaction transaction);

    List<Enrollment> findByTransactionTxRef(String txRef);


    @Query("SELECT e FROM Enrollment e JOIN FETCH e.transaction t " +
            "WHERE (:couponCode IS NULL OR t.couponCode = :couponCode)")
    List<Enrollment> findByTransaction_CouponCode(@Param("couponCode") String couponCode);

}
