package com.phegon.course.service;

import com.phegon.course.dto.CourseDTO;
import com.phegon.enums.CourseStatus;
import com.phegon.response.Response;
import org.springframework.data.domain.Page;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;


public interface CourseService {

    Response<?> createCourse(CourseDTO courseDTO);

    Response<?> updateCourse(CourseDTO courseDTO);

    Response<CourseDTO> getCourseById(Long id);

    Response<?> deleteCourse(Long id);

    Response<CourseDTO> getCourseDetails(Long courseId);

    Response<Page<CourseDTO>> getAndSearchAllCourses(String searchTerm, Long categoryId, int page, int size, CourseStatus status);

    Response<?> uploadCourseCoverPicture(MultipartFile multipartFile, Long courseId);

    Response<?> uploadCoursePromotionalVideo(MultipartFile multipartFile, Long courseId);

    Response<Page<CourseDTO>> getMyCoursesForInstructors(String searchTerm, int page, int size);

    Response<?> submitCourseForReview(Long courseId);

    Response<?> approveCourse(Long courseId);

    Response<?> requestChanges(Long courseId, String feedback);

    Response<List<CourseDTO>> getPopularCourses();

}