package com.phegonedu.resource.entity;

import com.phegonedu.enums.ResourceType;
import com.phegonedu.lecture.entity.Lecture;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;


@Entity
@Data
@Table(name = "resources")
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class Resource {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "lecture_id", nullable = false)
    private Lecture lecture; // The lecture this resource belongs to

    private String title;       // e.g., "Lecture 1 Slides", "Demo Code for Lecture 2"
    private String description; // Optional: More details about the resource

    @Enumerated(EnumType.STRING)
    private ResourceType resourceType; // PDF, ZIP, ExternalLink, etc.

    private String fileUrl;     // Path to the PDF, ZIP file, or external URL

    private String fileExtension; // Optional: e.g., "pdf", "zip"

    private LocalDateTime uploadedAt;
    private LocalDateTime updatedAt;

}