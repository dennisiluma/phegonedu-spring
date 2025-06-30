package com.phegonedu.section.entity;

import com.phegonedu.course.entity.Course;
import com.phegonedu.lecture.entity.Lecture;
import com.phegonedu.utils.DurationToLongConverter;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

@Entity
@Data
@Builder
@Table(name = "sections")
@AllArgsConstructor
@NoArgsConstructor
public class Section {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "course_id", nullable = false)
    private Course course;

    private String title;

    @Column(length = 1000)
    private String description;
    private String durationString;

    @Column
    @Convert(converter = DurationToLongConverter.class) // Converts to seconds in DB
    private Duration duration; // Stores duration in seconds (precise)

    @Column(nullable = false)
    private Integer position;

    @OneToMany(mappedBy = "section", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("position ASC")
    @Builder.Default
    private List<Lecture> lectures = new ArrayList<>();

    @Transient // Mark as transient to exclude from JPA persistence
    private Integer totalLectures;

}