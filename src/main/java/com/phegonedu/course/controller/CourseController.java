package com.phegonedu.course.controller;

import com.phegonedu.course.dto.CourseDTO;
import com.phegonedu.course.service.CourseService;
import com.phegonedu.enums.CourseStatus;
import com.phegonedu.response.Response;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/courses")
@RequiredArgsConstructor
public class CourseController {

    private final CourseService courseService;

    @PostMapping
    @PreAuthorize("hasAuthority('INSTRUCTOR')")
    public ResponseEntity<Response<?>> createCourse(@RequestBody @Valid CourseDTO courseDTO) {
        return ResponseEntity.ok(courseService.createCourse(courseDTO));
    }

    @PutMapping
    @PreAuthorize("hasAuthority('INSTRUCTOR')")
    public ResponseEntity<Response<?>> updateCourse(
            @RequestBody CourseDTO courseDTO) {
        return ResponseEntity.ok(courseService.updateCourse(courseDTO));
    }


    @PostMapping(value = "/cover", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Response<?>> uploadCourseCoverPicture(
            @RequestParam Long courseId,
            @RequestPart(value = "imageFile") MultipartFile imageFile) {
        return ResponseEntity.ok(courseService.uploadCourseCoverPicture(imageFile, courseId));
    }


    @PostMapping(value = "/promotional", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Response<?>> uploadCoursePromotionalVideo(
            @RequestParam Long courseId,
            @RequestPart(value = "imageFile") MultipartFile imageFile) {
        return ResponseEntity.ok(courseService.uploadCoursePromotionalVideo(imageFile, courseId));
    }


    @GetMapping("/{id}")
    public ResponseEntity<Response<CourseDTO>> getCourseById(@PathVariable Long id) {
        return ResponseEntity.ok(courseService.getCourseById(id));
    }


    //can be used to get all course, search and paginate
    @GetMapping
    public ResponseEntity<Response<Page<CourseDTO>>> searchAndGetAllCourses(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) CourseStatus status,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "100") int size) {
        return ResponseEntity.ok(courseService.getAndSearchAllCourses(search, categoryId, page, size, status));
    }


    @GetMapping("/instructor")
    @PreAuthorize("hasAuthority('INSTRUCTOR')")
    public ResponseEntity<Response<Page<CourseDTO>>> getMyCoursesForInstructors(
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "100") int size) {
        return ResponseEntity.ok(courseService.getMyCoursesForInstructors(search, page, size));
    }


    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('INSTRUCTOR') or hasAuthority('ADMIN')")
    public ResponseEntity<Response<?>> deleteCourse(@PathVariable Long id) {
        return ResponseEntity.ok(courseService.deleteCourse(id));
    }


    @PostMapping("/submit")
    public ResponseEntity<Response<?>> submitCourseForReview(@RequestParam Long courseId) {
        return ResponseEntity.ok(courseService.submitCourseForReview(courseId));
    }


    @PostMapping("/approve")
    public ResponseEntity<Response<?>> approveCourse(@RequestParam Long courseId) {
        return ResponseEntity.ok(courseService.approveCourse(courseId));
    }


    @PostMapping("/change")
    public ResponseEntity<Response<?>> requestChanges(@RequestParam Long courseId, @RequestParam String feedback) {
        return ResponseEntity.ok(courseService.requestChanges(courseId, feedback));
    }

}