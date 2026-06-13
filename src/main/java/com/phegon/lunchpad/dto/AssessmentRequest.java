package com.phegon.lunchpad.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.*;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AssessmentRequest {

    @NotBlank(message = "Name is required")
    @Size(min = 2, max = 255, message = "Name must be between 2 and 255 characters")
    private String name;

    @NotBlank(message = "Email is required")
    @Email(message = "Invalid email format")
    private String email;

    private String whatsapp;

    @NotBlank(message = "Track selection is required")
    private String track;

    private String comments;

    @NotNull(message = "Internet connection confirmation is required")
    private Boolean hasInternet;

    @NotNull(message = "Device confirmation is required")
    private Boolean hasDevice;

    @Min(value = 0, message = "Overall percentage must be between 0 and 100")
    @Max(value = 100, message = "Overall percentage must be between 0 and 100")
    private Integer overallPercentage;

    @NotEmpty(message = "Category scores are required")
    @Valid
    private List<CategoryScoreDTO> categoryScores;
}