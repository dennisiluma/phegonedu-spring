package com.phegon.lecture.entity;

import com.phegon.enums.ContentType;
import com.phegon.resource.entity.Link;
import com.phegon.resource.entity.Resource;
import com.phegon.section.entity.Section;
import com.phegon.utils.DurationToLongConverter;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Data
@Table(name = "lectures")
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class Lecture {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "section_id", nullable = false)
    private Section section; // The section to which this lecture belongs

    private String title;  // Title of the lecture

    @Enumerated(EnumType.STRING)
    private ContentType contentType; // Video, Text, PDF, Quiz, Assignment

    private String contentUrl; // Video URL, document path
    private String videoId;

    @OneToMany(mappedBy = "lecture", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @Builder.Default
    private List<Resource> resources = new ArrayList<>();

    @OneToMany(mappedBy = "lecture", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<Link> links = new ArrayList<>();

    @Column
    @Convert(converter = DurationToLongConverter.class) // Converts to seconds in DB
    private Duration duration; // Stores duration in seconds (precise)

    private String durationString; // Stores duration in seconds (precise)

    private int position;  // Position of the lecture within the section (to maintain order)
    private Boolean isPreview;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

}