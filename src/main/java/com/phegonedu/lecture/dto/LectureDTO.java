package com.phegonedu.lecture.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.phegonedu.enums.ContentType;
import com.phegonedu.resource.dtos.ResourceDTO;
import lombok.Data;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public class LectureDTO {
    private Long id;
    private Long sectionId; // ID of the section to which this lecture belongs
    private String title; // Title of the lecture
    private String description; // Brief description of the lecture content
    private ContentType contentType; // Video, Text, PDF, Quiz, Assignment
    private String contentUrl; // Video URL, document path
    private String videoId;
    private Duration duration;
    private String durationString; //e.g 1hr 30min

    private List<ResourceDTO> resources;

    private int position; // Position of the lecture within the section
    private Boolean isPreview; // Whether the lecture is available for preview
    private LocalDateTime createdAt; // Date and time the lecture was created
    private LocalDateTime updatedAt;


}