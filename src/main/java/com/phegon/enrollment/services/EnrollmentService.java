package com.phegon.enrollment.services;

import com.phegon.enrollment.dto.EnrollmentDTO;
import com.phegon.enrollment.dto.EnrollmentProgressDTO;
import com.phegon.enrollment.dto.EnrollmentRequest;
import com.phegon.response.Response;
import org.springframework.data.domain.Page;

public interface EnrollmentService {

    Response<Page<EnrollmentDTO>> getMyEnrollments(int page, int size);

    Response<?> enrollInCourse(Long courseId);

    Response<Boolean> checkEnrollment(Long courseId);

    Response<EnrollmentDTO> getEnrollmentById(Long enrollmentId);

    Response<EnrollmentDTO> getMyEnrollmentOnCourse(Long courseId);

    Response<?> markLectureComplete(Long courseId, Long lectureId);

    Response<EnrollmentProgressDTO> getEnrollmentProgress(Long courseId);

    Response<?> updateCourseProgress(Long courseId, Integer progress);

    Response<?> enrollFromCart(EnrollmentRequest enrollmentRequest);


}
