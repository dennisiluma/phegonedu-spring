package com.phegon.enrollment.dto;

import com.phegon.course.dto.CourseDTO;
import com.phegon.enums.CompletionStatus;
import com.phegon.enums.EnrollmentStatus;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Set;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class EnrollmentDTO {

    private Long id;

    //    private UserDTO student;
    private CourseDTO course;
    private String affiliateCode;
    private BigDecimal amount;
    private EnrollmentStatus enrollmentStatus; // Status of the enrollment: In Progress, Completed, etc.
    private CompletionStatus completionStatus; // weather the user has completed the course to earn a cergtificate
    private LocalDateTime enrolledAt;
    //    private TransactionDTO transaction;
    private Integer progress;
    private Set<Long> completedLectures;


//    private Long studentId;
//    private Long courseId;
//    private String courseTitle;


}