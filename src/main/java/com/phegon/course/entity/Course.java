package com.phegon.course.entity;

import com.phegon.auth_user.entity.User;
import com.phegon.category.entity.Category;
import com.phegon.enrollment.entity.Enrollment;
import com.phegon.enums.CourseStatus;
import com.phegon.review.entity.Review;
import com.phegon.section.entity.Section;
import com.phegon.utils.DurationToLongConverter;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;


@Entity
@Table(name = "courses")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Course {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String title;
    private String subtitle;

    @Column(length = 5000)
    private String description;

    @Column(precision = 10, scale = 2)
    private BigDecimal priceUsd;

    @Column(precision = 10, scale = 2)
    private BigDecimal priceNaira;

    private Boolean isFree;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "instructor_id", nullable = false)
    private User instructor;

    private String instructorName;


    // In Course.java
    @ManyToMany(cascade = {CascadeType.REMOVE}) // Or CascadeType.ALL
    @JoinTable(
            name = "course_categories",
            joinColumns = @JoinColumn(name = "course_id"),
            inverseJoinColumns = @JoinColumn(name = "category_id")
    )
    private List<Category> categories;

    // Sections (ordered)
    @OneToMany(mappedBy = "course", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("position ASC") // Sections maintain order
    @Builder.Default
    private List<Section> sections = new ArrayList<>();

    // Reviews
    @OneToMany(mappedBy = "course", cascade = CascadeType.ALL)
    @Builder.Default
    private List<Review> reviews = new ArrayList<>();

    private Double averageRating;
    private Integer totalReviews;
    private Boolean isBestseller = false;

    @OneToMany(mappedBy = "course")
    private List<Enrollment> enrollments;

    private String coverImageUrl;
    private String promotionalVideoUrl;
    private String durationString;

    @Column
    @Convert(converter = DurationToLongConverter.class) // Converts to seconds in DB
    private Duration duration; // Stores duration in seconds (precise)

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private CourseStatus status;


    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    private Integer totalEnrollments;

    private Integer totalLectures;
    private Integer totalSections;

}