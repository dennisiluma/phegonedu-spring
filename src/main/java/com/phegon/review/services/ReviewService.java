package com.phegon.review.services;


import com.phegon.response.Response;
import com.phegon.review.dtos.ReviewDTO;

import java.util.List;
import java.util.Map;

public interface ReviewService {
    Response<ReviewDTO> createReview(ReviewDTO reviewDTO);

    Response<List<ReviewDTO>> getReviewsForACourse(Long courseId);

    Map<String, Object> getCourseRatingSummary(Long courseId);

    Response<Double> getAverageRatingForCourse(Long courseId);
    Response<Boolean> checkIfIHaveReviewedThisCourse(Long courseId);
}