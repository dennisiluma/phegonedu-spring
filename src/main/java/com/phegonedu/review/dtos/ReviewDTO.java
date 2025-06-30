package com.phegonedu.review.dtos;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonIgnoreProperties(ignoreUnknown = true)
public class ReviewDTO {

    private Long id;
    private Long userId;
    private Long courseId;
    private Long enrollmentId;

    private String author; // Optional: for displaying the user who made the review
    private String authorPicture;

    @NotNull(message = "Rating is required")

    @DecimalMin(value = "1.0")
    @DecimalMax(value = "5.0")
    private Double rating; // 1.0-5.0 stars

    @Size(max = 500, message = "Comment cannot exceed 500 characters")
    private String comment;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;


}