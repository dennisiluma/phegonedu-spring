package com.phegonedu.review.services;


import com.phegonedu.response.Response;
import com.phegonedu.review.dtos.ReviewDTO;

import java.util.List;
import java.util.Map;

public interface ReviewService {
    Response<ReviewDTO> createReview(ReviewDTO reviewDTO);

    Response<List<ReviewDTO>> getReviewsForACourse(Long courseId);

    Map<String, Object> getCourseRatingSummary(Long courseId);

    Response<Double> getAverageRatingForCourse(Long courseId);
    Response<Boolean> checkIfIHaveReviewedThisCourse(Long courseId);
}