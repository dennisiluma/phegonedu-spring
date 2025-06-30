package com.phegonedu.enrollment.services;

import com.phegonedu.enrollment.dto.EnrollmentDTO;
import com.phegonedu.enrollment.dto.EnrollmentProgressDTO;
import com.phegonedu.enrollment.dto.EnrollmentRequest;
import com.phegonedu.response.Response;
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
