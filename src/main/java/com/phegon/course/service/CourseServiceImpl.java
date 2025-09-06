package com.phegon.course.service;

import com.phegon.auth_user.entity.User;
import com.phegon.auth_user.service.UserService;
import com.phegon.category.entity.Category;
import com.phegon.category.repo.CategoryRepository;
import com.phegon.category.service.CategoryService;
import com.phegon.course.dto.CourseDTO;
import com.phegon.course.entity.Course;
import com.phegon.course.repo.CourseRepository;
import com.phegon.enums.CourseStatus;
import com.phegon.exceptions.BadRequestException;
import com.phegon.exceptions.NotFoundException;
import com.phegon.exceptions.UnauthorizedAccessException;
import com.phegon.lecture.dto.LectureDTO;
import com.phegon.lecture.service.LectureService;
import com.phegon.notification.dto.NotificationDTO;
import com.phegon.notification.service.EmailService;
import com.phegon.response.Response;
import com.phegon.review.dtos.ReviewDTO;
import com.phegon.section.dto.SectionDTO;
import com.phegon.section.service.SectionService;
import com.phegon.storage.dto.VideoUploadResult;
import com.phegon.storage.service.FileStorageService;
import com.phegon.storage.service.VideoStorageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;


@Service
@RequiredArgsConstructor
@Slf4j
public class CourseServiceImpl implements CourseService {

    private final CourseRepository courseRepository;
    private final UserService userService;
    private final ModelMapper modelMapper;
    private final CategoryRepository categoryRepository;
    private final SectionService sectionService;
    private final LectureService lectureService;
    private final FileStorageService cloudFileStorageService;
    private final VideoStorageService videoStorageService;
    private final EmailService emailService;
    private final CategoryService categoryService;


    @Value("${frontend.base.url}")
    private String baseUrl;

    @Value("${email.to.receive.submitted.course}")
    private String submittedCourseEmail;

    @Override
    public Response<?> createCourse(CourseDTO courseDTO) {
        // Fetch the instructor
        User instructor = userService.getCurrentLoggedInUser();

        // Check if the instructor has the "INSTRUCTOR" role
        boolean isInstructor = instructor.getRoles().stream()
                .anyMatch(role -> role.getName().equals("INSTRUCTOR"));

        if (!isInstructor) {
            throw new UnauthorizedAccessException("Only users with the 'INSTRUCTOR' role can upload a course.");
        }

        // Fetch the categories
        List<Category> categories = categoryRepository.findAllById(courseDTO.getCategoryIds());

        if (categories.size() != courseDTO.getCategoryIds().size()) {
            throw new NotFoundException("One or more categories not found");
        }

        // Map DTO to Course entity
        Course course = modelMapper.map(courseDTO, Course.class);
        course.setInstructor(instructor);
        course.setInstructorName(instructor.getFirstName() + " " + instructor.getLastName());
        course.setCategories(categories);
        course.setUpdatedAt(LocalDateTime.now());
        course.setCreatedAt(LocalDateTime.now());

        // Save the course
        courseRepository.save(course);

        return Response.<CourseDTO>builder()
                .statusCode(HttpStatus.OK.value())
                .message("Course created successfully")
                .build();
    }

    @Override
    public Response<CourseDTO> updateCourse(CourseDTO courseDTO) {

        // Fetch the current logged-in instructor
        User instructor = userService.getCurrentLoggedInUser();

        // Fetch the existing course
        Course existingCourse = courseRepository.findById(courseDTO.getId())
                .orElseThrow(() -> new NotFoundException("Course not found with id: " + courseDTO.getId()));

        // Fetch the instructor associated with the course
        User instructorReal = existingCourse.getInstructor();

        existingCourse.setUpdatedAt(LocalDateTime.now());

        // Check if the current instructor is the same as the instructor of the course
        if (!instructor.getId().equals(instructorReal.getId())) {
            throw new UnauthorizedAccessException("You are not authorized to modify this course.");
        }

        // Update the course fields only if they are not null
        if (courseDTO.getTitle() != null) {
            existingCourse.setTitle(courseDTO.getTitle());
        }
        if (courseDTO.getSubtitle() != null) {
            existingCourse.setSubtitle(courseDTO.getSubtitle());
        }
        if (courseDTO.getDescription() != null) {
            existingCourse.setDescription(courseDTO.getDescription());
        }
        if (courseDTO.getPriceUsd() != null) {
            existingCourse.setPriceUsd(courseDTO.getPriceUsd());
        }

        if (courseDTO.getPriceNaira() != null) {
            existingCourse.setPriceNaira(courseDTO.getPriceNaira());
        }

        if (courseDTO.getStatus() != null) {
            existingCourse.setStatus(courseDTO.getStatus());
        }
        if (courseDTO.getIsFree() != null) {
            existingCourse.setIsFree(courseDTO.getIsFree());
        }

        // Update the categories if categoryIds are provided and not null/empty
        if (courseDTO.getCategoryIds() != null && !courseDTO.getCategoryIds().isEmpty()) {
            List<Category> categories = categoryRepository.findAllById(courseDTO.getCategoryIds());
            if (categories.size() != courseDTO.getCategoryIds().size()) {
                throw new NotFoundException("One or more categories not found");
            }
            existingCourse.setCategories(categories);
        }

        // Save the updated course
        courseRepository.save(existingCourse);

        // Return the response
        return Response.<CourseDTO>builder()
                .statusCode(HttpStatus.OK.value())
                .message("Course updated successfully")
                .build();
    }


    @Override
    public Response<CourseDTO> getCourseById(Long id) {

        Course course = courseRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Course not found with ID: " + id));

        CourseDTO courseDTO = modelMapper.map(course, CourseDTO.class);


        // Manually map the category entities to a list of their IDs
        if (course.getCategories() != null) {
            List<Long> categoryIds = course.getCategories().stream()
                    .map(Category::getId) // Extracts the ID from each Category object
                    .collect(Collectors.toList());
            courseDTO.setCategoryIds(categoryIds);
        }

        //we want to set the author of the review
        if (courseDTO.getReviews() != null) {
            List<ReviewDTO> updatedReviews = courseDTO.getReviews().stream()
                    .peek(reviewDTO -> {
                        course.getReviews().stream()
                                .filter(originalReview -> originalReview.getId().equals(reviewDTO.getId()))
                                .findFirst()
                                .ifPresent(originalReview -> {
                                    if (originalReview.getUser() != null) {
                                        reviewDTO.setAuthorPicture(originalReview.getUser().getProfileUrl());
                                        reviewDTO.setAuthor(originalReview.getUser().getFirstName() + " " + originalReview.getUser().getLastName());
                                    }
                                });
                    })
                    .collect(Collectors.toList());
            courseDTO.setReviews(updatedReviews);
        }

        return Response.<CourseDTO>builder()
                .statusCode(HttpStatus.OK.value())
                .message("Course retrieved successfully")
                .data(courseDTO)
                .build();
    }


    @Override
    public Response<CourseDTO> getCourseDetails(Long courseId) {

        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new NotFoundException("Course not found"));

        CourseDTO courseDetails = new CourseDTO();
        courseDetails.setId(course.getId());
        courseDetails.setTitle(course.getTitle());
        courseDetails.setSubtitle(course.getSubtitle());
        courseDetails.setDescription(course.getDescription());

        // Fetch sections and lectures
        Response<List<SectionDTO>> sectionsResponse = sectionService.getAllSectionsByCourseId(courseId);
        if (sectionsResponse.getData() != null) {
            for (SectionDTO section : sectionsResponse.getData()) {
                Response<List<LectureDTO>> lecturesResponse = lectureService.getAllLecturesBySectionId(section.getId());
                section.setLectures(lecturesResponse.getData());
            }
            courseDetails.setSections(sectionsResponse.getData());
        }

        return Response.<CourseDTO>builder()
                .statusCode(HttpStatus.OK.value())
                .message("successful")
                .data(courseDetails)
                .build();

    }


    @Override
    public Response<?> deleteCourse(Long id) {

        User user = userService.getCurrentLoggedInUser();

        Course course = courseRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Course Not Found"));

        // Check if the user is an Admin
        boolean isAdmin = user.getRoles().stream()
                .anyMatch(role -> role.getName().equals("ADMIN"));

        // If the user is not an Admin, check if they are the owner of the course
        if (!isAdmin && !user.getId().equals(course.getInstructor().getId())) {
            throw new UnauthorizedAccessException("You are not authorized to delete this course.");
        }

        // Delete the course (the existence is already checked above)
        courseRepository.deleteById(id);

        return Response.<Void>builder()
                .statusCode(HttpStatus.OK.value())
                .message("Course deleted successfully")
                .build();
    }


    @Override
    public Response<Page<CourseDTO>> getAndSearchAllCourses(String searchTerm, Long categoryId, int page, int size, CourseStatus status) {

        log.info("INSIDE getAndSearchAllCourses()");

        // Validate parameters
        if (page < 1) throw new BadRequestException("Page must be ≥ 1");
        if (size < 1) throw new BadRequestException("Size must be ≥ 1");

        // Step 1: Get all category IDs, including parent and subcategories
        List<Long> allCategoryIds = null;
        if (categoryId != null) {
            allCategoryIds = categoryService.getParentCategoryIdsWithSubcategories(categoryId);
        }

        // Create page request with sorting by ID descending
        Pageable pageable = PageRequest.of(
                page - 1, // Convert to 0-based index
                size,
                Sort.by(Sort.Direction.DESC, "id")
        );

        // Step 2: Build the Specification dynamically with the list of IDs
        Specification<Course> courseSpec = CourseSpecifications.filterAndSearch(allCategoryIds, searchTerm, status);

        log.info("CourseSpecifications passed");

        // Execute the query using the specification and pageable
        Page<Course> coursesPage = courseRepository.findAll(courseSpec, pageable);

        log.info("courseRepository.findALl() passed");

        // Map to DTO using ModelMapper and remove sections/reviews
        Page<CourseDTO> dtoPage = coursesPage.map(course -> {
            CourseDTO dto = modelMapper.map(course, CourseDTO.class);
            dto.setSections(null); // Remove sections to match other methods
            dto.setReviews(null); // Remove reviews to match other methods
            return dto;
        });

        log.info("dtoPage build passed");

        return Response.<Page<CourseDTO>>builder()
                .statusCode(HttpStatus.OK.value())
                .message("Courses retrieved successfully")
                .data(dtoPage)
                .meta(createPaginationMeta(dtoPage, page, size))
                .build();
    }


//    @Override
//    public Response<Page<CourseDTO>> getAndSearchAllCourses(String searchTerm, Long categoryId, int page, int size, CourseStatus status) {
//
//        log.info("INSIDE getAndSearchAllCourses()");
//
//        // Validate parameters
//        if (page < 1) throw new BadRequestException("Page must be ≥ 1");
//        if (size < 1) throw new BadRequestException("Size must be ≥ 1");
//
//        // Create page request with sorting by ID descending
//        Pageable pageable = PageRequest.of(
//                page - 1, // Convert to 0-based index
//                size,
//                Sort.by(Sort.Direction.DESC, "id")
//        );
//
//        // Build the Specification dynamically using CourseSpecifications
//        Specification<Course> courseSpec = CourseSpecifications.filterAndSearch(categoryId, searchTerm, status);
//
//        log.info("CourseSpecifications passed");
//
//        // Execute the query using the specification and pageable
//        Page<Course> coursesPage = courseRepository.findAll(courseSpec, pageable);
//
//
//        log.info("courseRepository.findALl() passed");
//
//        // Map to DTO using ModelMapper and remove sections/reviews
//        Page<CourseDTO> dtoPage = coursesPage.map(course -> {
//            CourseDTO dto = modelMapper.map(course, CourseDTO.class);
//            dto.setSections(null); // Remove sections to match other methods
//            dto.setReviews(null); // Remove reviews to match other methods
//            return dto;
//        });
//
//
//        log.info("dtoPage build passed");
//
//        return Response.<Page<CourseDTO>>builder()
//                .statusCode(200)
//                .message("Courses retrieved successfully")
//                .data(dtoPage)
//                .meta(createPaginationMeta(dtoPage, page, size))
//                .build();
//    }


    @Override
    public Response<?> uploadCoursePromotionalVideo(MultipartFile multipartFile, Long courseId) {

        if (multipartFile == null || multipartFile.isEmpty()) throw new BadRequestException("Multimedia file empty");

        Course course = courseRepository.findById(courseId).orElseThrow(() -> new NotFoundException("Course Not Found"));

        User user = userService.getCurrentLoggedInUser();

        if (!user.getId().equals(course.getInstructor().getId()))
            throw new BadRequestException("User is not the owner of the course");

        // Step 1: Check for existing content and delete from S3 if exists
        if (course.getPromotionalVideoUrl() != null && !course.getPromotionalVideoUrl().isEmpty()) {
            try {
                cloudFileStorageService.deleteFileByUrl(course.getPromotionalVideoUrl());
                log.info("Deleted old promotional video for course");
            } catch (Exception e) {
                log.error("Failed to delete old promotional video for course: {}", e.getMessage());
            }
        }

        String fileName = "promotional/" + UUID.randomUUID() + "_" + multipartFile.getOriginalFilename();

        VideoUploadResult videoUploadResult = videoStorageService.uploadVideo(fileName, multipartFile);

        log.info("VIDEOM LINK PROMOTIONAL IS: {}", videoUploadResult);

        course.setPromotionalVideoUrl(videoUploadResult.getPlaybackUrl().toString());

        courseRepository.save(course);

        return Response.builder()
                .statusCode(HttpStatus.OK.value())
                .message("Successfully updated promotional video")
                .build();
    }

    @Override
    public Response<?> uploadCourseCoverPicture(MultipartFile multipartFile, Long courseId) {

        if (multipartFile == null || multipartFile.isEmpty()) throw new BadRequestException("Multimedia file empty");

        Course course = courseRepository.findById(courseId).orElseThrow(() -> new NotFoundException("Course Not Found"));

        User user = userService.getCurrentLoggedInUser();

        if (!user.getId().equals(course.getInstructor().getId()))
            throw new BadRequestException("User is not the owner of the course");

        // Step 1: Check for existing content and delete from S3 if exists
        if (course.getCoverImageUrl() != null && !course.getCoverImageUrl().isEmpty()) {
            try {
                cloudFileStorageService.deleteFileByUrl(course.getCoverImageUrl());
                log.info("Deleted old content for course cover");
            } catch (Exception e) {
                log.error("Failed to delete old cover  for course: {}", e.getMessage());
            }
        }

        String fileName = "cover/" + UUID.randomUUID() + "_" + multipartFile.getOriginalFilename();

        String imageUrLink = cloudFileStorageService.uploadFile(fileName, multipartFile).toString();

        course.setCoverImageUrl(imageUrLink);

        courseRepository.save(course);

        return Response.builder()
                .statusCode(HttpStatus.OK.value())
                .message("Successfully uploaded")
                .build();
    }

    @Override
    public Response<Page<CourseDTO>> getMyCoursesForInstructors(String searchTerm, int page, int size) {

        User instructor = userService.getCurrentLoggedInUser();

        // Validate parameters
        if (page < 1) throw new BadRequestException("Page must be ≥ 1");
        if (size < 1) throw new BadRequestException("Size must be ≥ 1");

        // Create page request with sorting by ID descending
        Pageable pageable = PageRequest.of(
                page - 1, // Convert to 0-based index
                size,
                Sort.by(Sort.Direction.DESC, "id")
        );


        Page<Course> coursesPage = (searchTerm == null || searchTerm.trim().isEmpty())
                ? courseRepository.findByInstructor(instructor, pageable)
                : courseRepository.findByInstructorAndSearchTerm(instructor, searchTerm.trim(), pageable);

        // Map to DTO using ModelMapper and remove sections
        Page<CourseDTO> dtoPage = coursesPage.map(course -> {
            CourseDTO dto = modelMapper.map(course, CourseDTO.class);
            dto.setSections(null); // Remove sections to match other methods
            dto.setReviews(null);
            return dto;
        });

        return Response.<Page<CourseDTO>>builder()
                .statusCode(200)
                .message("Courses retrieved successfully")
                .data(dtoPage)
                .meta(createPaginationMeta(dtoPage, page, size))
                .build();
    }


    @Override
    public Response<?> submitCourseForReview(Long courseId) {

        User currentUser = userService.getCurrentLoggedInUser();

        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new NotFoundException("Course not found"));

        if (!currentUser.getId().equals(course.getInstructor().getId())) {
            throw new BadRequestException("You are not authorized to access this course.");
        }

        // Validate course can be submitted
        if (course.getStatus() != CourseStatus.DRAFT && course.getStatus() != CourseStatus.CHANGES_REQUESTED) {
            throw new IllegalStateException("Course must be in DRAFT or Requested Change status to submit for review");
        }

        course.setStatus(CourseStatus.UNDER_REVIEW);
        course.setUpdatedAt(LocalDateTime.now());
        courseRepository.save(course);

        // Send notification to admin
        Map<String, Object> adminTemplateVars = new HashMap<>();
        adminTemplateVars.put("courseTitle", course.getTitle());
        adminTemplateVars.put("instructorName", course.getInstructorName());
        adminTemplateVars.put("reviewLink", baseUrl + "/admin/course-reviews" + courseId);
        adminTemplateVars.put("dashboardLink", baseUrl + "/instructor/courses");

        NotificationDTO adminNotification = NotificationDTO.builder()
                .recipient(submittedCourseEmail)
                .subject("New Course Submitted: " + course.getTitle())
                .templateName("email/admin-notification")
                .templateVariables(adminTemplateVars)
                .build();

        emailService.sendEmail(adminNotification);

        // Send confirmation to instructor
        Map<String, Object> instructorTemplateVars = new HashMap<>();
        instructorTemplateVars.put("instructorName", course.getInstructorName());
        instructorTemplateVars.put("courseTitle", course.getTitle());
        instructorTemplateVars.put("submissionDate", LocalDateTime.now());
        instructorTemplateVars.put("dashboardLink", baseUrl + "/instructor/courses");

        NotificationDTO instructorNotification = NotificationDTO.builder()
                .recipient(course.getInstructor().getEmail())
                .subject("Course Submitted for Review: " + course.getTitle())
                .templateName("email/instructor-submission-confirmation")
                .templateVariables(instructorTemplateVars)
                .build();

        emailService.sendEmail(instructorNotification);

        return Response.builder()
                .statusCode(200)
                .message("Course submitted for review successfully")
                .build();
    }


    @Override
    @Transactional
    public Response<?> approveCourse(Long courseId) {
        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new NotFoundException("Course not found"));

        course.setStatus(CourseStatus.LIVE);
        course.setUpdatedAt(LocalDateTime.now());
        courseRepository.save(course);

        // Send approval email to instructor
        Map<String, Object> approvalVars = new HashMap<>();
        approvalVars.put("instructorName", course.getInstructorName());
        approvalVars.put("courseTitle", course.getTitle());
        approvalVars.put("courseLink", baseUrl + "/courses/" + courseId);

        NotificationDTO approvalEmail = NotificationDTO.builder()
                .recipient(course.getInstructor().getEmail())
                .subject("Course Approved: " + course.getTitle())
                .templateName("email/course-approved")
                .templateVariables(approvalVars)
                .build();

        emailService.sendEmail(approvalEmail);

        return Response.builder()
                .statusCode(200)
                .message("Course approved and published successfully")
                .build();
    }


    @Override
    @Transactional
    public Response<?> requestChanges(Long courseId, String feedback) {
        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new NotFoundException("Course not found"));

        course.setStatus(CourseStatus.CHANGES_REQUESTED);
        course.setUpdatedAt(LocalDateTime.now());
        courseRepository.save(course);

        // Send changes requested email
        Map<String, Object> changeVars = new HashMap<>();
        changeVars.put("instructorName", course.getInstructorName());
        changeVars.put("courseTitle", course.getTitle());
        changeVars.put("feedback", feedback);
        changeVars.put("editLink", baseUrl + "/instructor/courses/" + courseId + "/edit");

        NotificationDTO changesEmail = NotificationDTO.builder()
                .recipient(course.getInstructor().getEmail())
                .subject("Changes Required: " + course.getTitle())
                .templateName("email/changes-requested")
                .templateVariables(changeVars)
                .build();

        emailService.sendEmail(changesEmail);

        return Response.builder()
                .statusCode(200)
                .message("Changes requested successfully")
                .build();
    }


    @Override
    public Response<List<CourseDTO>> getPopularCourses() {
        Pageable topTen = PageRequest.of(0, 10);
        List<Course> popularCourses = courseRepository.findPopularCourses(topTen);

        List<CourseDTO> popularCourseDTOs = popularCourses.stream()
                .map(course -> {
                    CourseDTO dto = modelMapper.map(course, CourseDTO.class);
                    dto.setSections(null); // Remove sections to match other methods
                    dto.setReviews(null); // Remove reviews to match other methods
                    return dto;
                }) // Corrected: removed the extra closing brace and parenthesis
                .collect(Collectors.toList());

        return Response.<List<CourseDTO>>builder()
                .statusCode(HttpStatus.OK.value())
                .message("Popular courses fetched successfully")
                .data(popularCourseDTOs)
                .build();
    }


    private Map<String, Serializable> createPaginationMeta(Page<?> page, int currentPage, int pageSize) {
        return Map.of(
                "totalItems", page.getTotalElements(),
                "totalPages", page.getTotalPages(),
                "currentPage", currentPage,
                "pageSize", pageSize,
                "hasNext", page.hasNext(),
                "hasPrevious", page.hasPrevious()
        );
    }


//    private void deleteExistingContentFromS3(String contentUrl) {
//        try {
//            // Extract S3 key from URL
//            String key = extractS3KeyFromUrl(contentUrl);
//            if (key != null) {
//                cloudFileStorageService.deleteFileByUrl(key);
//            }
//        } catch (Exception e) {
//            log.error("Error deleting S3 file: {}", e.getMessage());
//        }
//    }


//    private String extractS3KeyFromUrl(String url) {
//        // Assuming URL format: https://bucket.s3.region.amazonaws.com/key
//        try {
//            URI uri = URI.create(url);
//            return uri.getPath().substring(1); // Remove leading slash
//        } catch (IllegalArgumentException e) {
//            log.info("Invalid content URL format: {}", url);
//            return null;
//        }
//    }

}