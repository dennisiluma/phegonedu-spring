package com.phegonedu.enrollment.controllers;

import com.phegonedu.enrollment.dto.EnrollmentDTO;
import com.phegonedu.enrollment.dto.EnrollmentProgressDTO;
import com.phegonedu.enrollment.dto.EnrollmentRequest;
import com.phegonedu.enrollment.services.EnrollmentService;
import com.phegonedu.response.Response;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;


@RestController
@RequestMapping("/api/enrollments")
@RequiredArgsConstructor
public class EnrollmentController {

    private final EnrollmentService enrollmentService;

    @GetMapping("/my-enrollments")
    public ResponseEntity<Response<Page<EnrollmentDTO>>> getMyEnrollments(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "100") int size) {
        return ResponseEntity.ok(enrollmentService.getMyEnrollments(page, size));
    }

    @PostMapping("/enroll")
    public ResponseEntity<Response<?>> enrollInCourse(
            @RequestBody EnrollmentRequest request) {  // Changed to @RequestBody
        return ResponseEntity.ok(enrollmentService.enrollInCourse(request.getCourseId()));
    }

    @GetMapping("/check/{courseId}")
    public ResponseEntity<Response<Boolean>> checkEnrollment(
            @PathVariable Long courseId) {
        return ResponseEntity.ok(enrollmentService.checkEnrollment(courseId));
    }

    @GetMapping("/{enrollmentId}")
    public ResponseEntity<Response<EnrollmentDTO>> getEnrollmentById(
            @PathVariable Long enrollmentId) {
        return ResponseEntity.ok(enrollmentService.getEnrollmentById(enrollmentId));
    }

    @GetMapping("/course/{courseId}")
    public ResponseEntity<Response<EnrollmentDTO>> getMyEnrollmentByCourseId(
            @PathVariable Long courseId) {
        return ResponseEntity.ok(enrollmentService.getMyEnrollmentOnCourse(courseId));
    }


    @PostMapping("/progress/mark-complete")
    public ResponseEntity<Response<?>> markLectureComplete(
            @RequestParam Long courseId,
            @RequestParam Long lectureId) {
        Response<?> response = enrollmentService.markLectureComplete(courseId, lectureId);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/progress/{courseId}")
    public ResponseEntity<Response<EnrollmentProgressDTO>> getEnrollmentProgress(
            @PathVariable Long courseId) {
        Response<EnrollmentProgressDTO> response = enrollmentService.getEnrollmentProgress(courseId);
        return ResponseEntity.ok(response);
    }

    @PutMapping("/progress/{courseId}")
    public ResponseEntity<Response<?>> updateCourseProgress(
            @PathVariable Long courseId,
            @RequestParam @Min(0) @Max(100) Integer progress) {
        Response<?> response = enrollmentService.updateCourseProgress(courseId, progress);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/checkout")
    public ResponseEntity<Response<?>> enrollFromCart(@RequestBody EnrollmentRequest enrollmentRequest) {
        return ResponseEntity.ok(enrollmentService.enrollFromCart(enrollmentRequest));
    }


}