package com.phegonedu.enrollment.entity;

import com.phegonedu.auth_user.entity.User;
import com.phegonedu.course.entity.Course;
import com.phegonedu.enums.CompletionStatus;
import com.phegonedu.enums.EnrollmentStatus;
import com.phegonedu.enums.PaymentCurrency;
import com.phegonedu.transaction.entity.Transaction;
import jakarta.persistence.*;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

@Entity
@Data
@Table(name = "enrollments")
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class Enrollment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "student_id", nullable = false)
    private User student;

    @ManyToOne
    @JoinColumn(name = "course_id", nullable = false)
    private Course course;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "transaction_id")
    private Transaction transaction;

    private String affiliateCode; // If the student enrolled via an affiliate link

    private BigDecimal amount; // Amount the student has paid for the course

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private EnrollmentStatus enrollmentStatus;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private CompletionStatus completionStatus; // weather the user has completed the course to earn a cergtificate

    private LocalDateTime enrolledAt;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private PaymentCurrency currency;

    @Min(0)
    @Max(100)
    private Integer progress; // Percentage (0-100)

    @ElementCollection
    @CollectionTable(name = "completed_lectures", joinColumns = @JoinColumn(name = "enrollment_id"))
    @Column(name = "lecture_id")
    private Set<Long> completedLectures = new HashSet<>();

    private LocalDateTime lastAccessedAt;


    // Helper method to update progress
    public void updateProgress(int totalLectures) {
        if (totalLectures > 0) {
            this.progress = (int) Math.round((double) completedLectures.size() / totalLectures * 100);
            if (this.progress >= 100) {
                this.completionStatus = CompletionStatus.COMPLETED;
            } else if (this.progress > 0) {
                this.completionStatus = CompletionStatus.IN_PROGRESS;
            }
        }
    }

}