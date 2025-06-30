package com.phegonedu.resource.dtos;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.phegonedu.enums.ResourceType;
import lombok.Data;

import java.time.LocalDateTime;


@Data
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ResourceDTO {

    private Long id;

    private Long lectureId;

//    private LectureDTO lecture;

    private String title;
    private String description;

    private ResourceType resourceType;

    private String fileUrl;

    private String fileExtension;

    private LocalDateTime uploadedAt;
    private LocalDateTime updatedAt;

}