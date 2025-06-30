package com.phegonedu.section.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.phegonedu.lecture.dto.LectureDTO;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;


@Data
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public class SectionDTO {

    private Long id;

    private String title;
    private String description;
    private String durationString;

    private Integer position;

    private List<LectureDTO> lectures;

    private Integer totalLectures;

    private Long courseId;
    private LocalDateTime createdAt;

}
