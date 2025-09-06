package com.phegon.category.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Data;

import java.util.List;

@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonIgnoreProperties(ignoreUnknown = true)
public class CategoryDTO {
    private Long id;
    private String name; // Full-Stack, Frontend, Backend, DevOps, Mobile
    private String description;
    private List<Long> courseIds; // IDs of the courses that belong to this category


    // New field to represent the parent category's ID
    private Long parentId;

    // To show the subcategories in a response
    private List<CategoryDTO> subcategories;
}