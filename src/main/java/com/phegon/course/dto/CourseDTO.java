package com.phegon.course.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.phegon.enums.CourseStatus;
import com.phegon.review.dtos.ReviewDTO;
import com.phegon.section.dto.SectionDTO;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public class CourseDTO {

    private Long id;

    //REQUEST FIELDS
    private String title;
    private String subtitle;
    private String description;
    private BigDecimal priceUsd;
    private BigDecimal priceNaira;
    private Boolean isFree;
    private CourseStatus status;
    private List<Long> categoryIds;

    //    private UserDTO instructor;
    private String instructorName;
    private Long instructorId;
    private List<SectionDTO> sections;
    private List<ReviewDTO> reviews;
    private String coverImageUrl;
    private String promotionalVideoUrl;
    private String durationString;
    private Double averageRating;
    private Integer totalReviews;

    private Boolean isBestseller;

    private Integer totalLectures;
    private Integer totalEnrollments;

    private List<Long> sectionIds;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;


}