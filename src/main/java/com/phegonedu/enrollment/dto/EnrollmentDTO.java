package com.phegonedu.enrollment.dto;

import com.phegonedu.course.dto.CourseDTO;
import com.phegonedu.enums.CompletionStatus;
import com.phegonedu.enums.EnrollmentStatus;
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