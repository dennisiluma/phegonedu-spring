package com.phegonedu.review.controller;

import com.phegonedu.response.Response;
import com.phegonedu.review.dtos.ReviewDTO;
import com.phegonedu.review.services.ReviewService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/reviews")
@RequiredArgsConstructor
public class ReviewController {

    private final ReviewService reviewService;

    @PostMapping
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Response<ReviewDTO>> createReview(@RequestBody ReviewDTO reviewDTO) {
        System.out.println(reviewDTO.toString());
        return ResponseEntity.ok(reviewService.createReview(reviewDTO));
    }

    @GetMapping("/course/{courseId}")
    public ResponseEntity<Response<List<ReviewDTO>>> getReviewsForCourse(@PathVariable Long courseId) {
        return ResponseEntity.ok(reviewService.getReviewsForACourse(courseId));
    }

    @GetMapping("/course/average-rating/{courseId}")
    public ResponseEntity<Response<Double>> getAverageRatingForCourse(@PathVariable Long courseId) {
        return ResponseEntity.ok(reviewService.getAverageRatingForCourse(courseId));
    }
    @GetMapping("/course/check/{courseId}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Response<Boolean>> checkIfIHaveReviewedThisCourse(@PathVariable Long courseId) {
        return ResponseEntity.ok(reviewService.checkIfIHaveReviewedThisCourse(courseId));
    }

}