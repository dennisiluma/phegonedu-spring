package com.phegon.review.services;

import com.phegon.auth_user.entity.User;
import com.phegon.auth_user.service.UserService;
import com.phegon.course.entity.Course;
import com.phegon.course.repo.CourseRepository;
import com.phegon.enrollment.entity.Enrollment;
import com.phegon.enrollment.repo.EnrollmentRepository;
import com.phegon.exceptions.BadRequestException;
import com.phegon.exceptions.NotFoundException;
import com.phegon.response.Response;
import com.phegon.review.dtos.ReviewDTO;
import com.phegon.review.entity.Review;
import com.phegon.review.repositories.ReviewRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class ReviewServiceImpl implements ReviewService {

    private final ReviewRepository reviewRepository;
    private final UserService userService;
    private final CourseRepository courseRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final ModelMapper modelMapper;


    @Override
    @Transactional
    public Response<ReviewDTO> createReview(ReviewDTO reviewDTO) {

        log.info("Course id: {}", reviewDTO.getCourseId());
        log.info("Enrollment id: {}", reviewDTO.getEnrollmentId());

        User currentUser = userService.getCurrentLoggedInUser();

        // Validate required fields
        if (reviewDTO.getCourseId() == null || reviewDTO.getEnrollmentId() == null) {
            throw new BadRequestException("Course ID and Enrollment ID are required");
        }

        Course course = courseRepository.findById(reviewDTO.getCourseId())
                .orElseThrow(() -> new NotFoundException("Course not found with id: " + reviewDTO.getCourseId()));

        Enrollment enrollment = enrollmentRepository.findById(reviewDTO.getEnrollmentId())
                .orElseThrow(() -> new NotFoundException("Enrollment not found with id: " + reviewDTO.getEnrollmentId()));

        // Validate ownership
        if (!enrollment.getStudent().getId().equals(currentUser.getId())) {
            throw new BadRequestException("Enrollment does not belong to the current user.");
        }

        if (!enrollment.getCourse().getId().equals(course.getId())) {
            throw new BadRequestException("Enrollment is not for the specified course.");
        }

        // Check if review already exists for this user and course
        Optional<Review> existingReview = reviewRepository.findByUserAndCourse(currentUser, course);

        Review review;
        if (existingReview.isPresent()) {
            // Update existing review
            review = existingReview.get();
            review.setRating(reviewDTO.getRating());
            review.setComment(reviewDTO.getComment());
            review.setUpdatedAt(LocalDateTime.now());
        } else {
            // Create new review
            review = Review.builder()
                    .user(currentUser)
                    .course(course)
                    .rating(reviewDTO.getRating())
                    .comment(reviewDTO.getComment())
                    .createdAt(LocalDateTime.now())
                    .updatedAt(LocalDateTime.now())
                    .build();
        }

        reviewRepository.save(review);


        Map<String, Object> res = getCourseRatingSummary(reviewDTO.getCourseId());

        //update the reviews and total ratings a course;
        Double averageRating = (Double) res.get("averageRating");
        Integer totalReviews = (Integer) res.get("totalReviews");

        course.setTotalReviews(totalReviews);
        course.setAverageRating(averageRating);

        courseRepository.save(course);

        return Response.<ReviewDTO>builder()
                .statusCode(HttpStatus.OK.value())
                .message(existingReview.isPresent() ? "Review updated successfully" : "Review created successfully")
                .build();
    }


    @Override
    public Response<List<ReviewDTO>> getReviewsForACourse(Long courseId) {

        List<Review> reviews = reviewRepository.findByCourseIdOrderByIdDesc(courseId);

        List<ReviewDTO> reviewDTOs = reviews.stream()
                .map(review -> {
                    ReviewDTO dto = modelMapper.map(review, ReviewDTO.class);
                    dto.setUserId(review.getUser().getId());
                    dto.setAuthor(review.getUser().getFirstName() + " " + review.getUser().getLastName());
                    return dto;
                })
                .collect(Collectors.toList());


        return Response.<List<ReviewDTO>>builder()
                .statusCode(HttpStatus.OK.value())
                .message("Reviews retrieved successfully")
                .data(reviewDTOs)
                .build();
    }

    //GET AVERAGE RATINGS AND TOTAL REVIEWS COUNTS
    @Override
    public Map<String, Object> getCourseRatingSummary(Long courseId) {

        if (!courseRepository.existsById(courseId)) {
            throw new NotFoundException("Course not found with id: " + courseId);
        }

        Double averageRating = reviewRepository.findAverageRatingByCourseId(courseId);
        Integer reviewCount = reviewRepository.countByCourseId(courseId);

        if (averageRating == null) {
            averageRating = 0.0;
        }

        double roundedAverage = Math.round(averageRating * 10) / 10.0;

        Map<String, Object> response = new HashMap<>();
        response.put("averageRating", roundedAverage);
        response.put("totalReviews", reviewCount);
        response.put("courseId", courseId);

        return response;
    }


    @Override
    public Response<Double> getAverageRatingForCourse(Long courseId) {

        // Verify course exists
        if (!courseRepository.existsById(courseId)) {
            throw new NotFoundException("Course not found with id: " + courseId);
        }

        // Get average rating
        Double averageRating = reviewRepository.findAverageRatingByCourseId(courseId);

        // Handle case when no reviews exist
        if (averageRating == null) {
            averageRating = 0.0;
        }

        // Round to 1 decimal place (e.g., 8.5)
        double roundedAverage = Math.round(averageRating * 10) / 10.0;

        return Response.<Double>builder()
                .statusCode(HttpStatus.OK.value())
                .message("Average rating retrieved successfully")
                .data(roundedAverage)
                .build();
    }


    @Transactional(readOnly = true) // This method only reads data
    public Response<Boolean> checkIfIHaveReviewedThisCourse(Long courseId) {
        log.info("Checking if current user has reviewed course with ID: {}", courseId);

        User currentUser = userService.getCurrentLoggedInUser();

        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new NotFoundException("Course not found with ID: " + courseId));


        // Use the newly added existsByUserAndCourseId method from the repository
        Boolean haveReviewed = reviewRepository.existsByUserAndCourseId(currentUser, courseId);

        log.info("User {} has reviewed course {}: {}", currentUser.getEmail(), courseId, haveReviewed);

        return Response.<Boolean>builder()
                .statusCode(HttpStatus.OK.value())
                .message(haveReviewed ? "User has reviewed this course." : "User has not reviewed this course.")
                .data(haveReviewed)
                .build();
    }

}