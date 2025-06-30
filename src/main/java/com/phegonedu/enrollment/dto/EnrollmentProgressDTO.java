package com.phegonedu.enrollment.dto;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.Set;

@Data
@Builder
public class EnrollmentProgressDTO {
    private Long enrollmentId;
    private Long courseId;
    private Integer progress;
    private Set<Long> completedLectures;
    private LocalDateTime lastAccessedAt;


}