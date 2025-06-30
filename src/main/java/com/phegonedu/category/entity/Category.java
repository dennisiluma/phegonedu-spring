package com.phegonedu.category.entity;

import com.phegonedu.course.entity.Course;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Entity
@Data
@Table(name = "categories")
@AllArgsConstructor
@NoArgsConstructor
public class Category {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true)
    @NotBlank(message = "category is required")
    private String name; // Full-Stack, Frontend, Backend, DevOps, Mobile

    private String description;

    @ManyToMany(mappedBy = "categories")
    private List<Course> courses; // Courses that belong to this category
}