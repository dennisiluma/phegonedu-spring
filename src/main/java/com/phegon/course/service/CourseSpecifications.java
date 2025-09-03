package com.phegon.course.service;

import com.phegon.category.entity.Category;
import com.phegon.course.entity.Course;
import com.phegon.enums.CourseStatus;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;

public class CourseSpecifications {

    /**
     * Creates a Specification to filter courses by a list of category IDs.
     *
     * @param categoryIds A list of category IDs to filter by.
     * @return A Specification for filtering by category IDs.
     */
    public static Specification<Course> hasCategoryIds(List<Long> categoryIds) {
        return (root, query, criteriaBuilder) -> {
            // Join the categories collection of the Course entity
            Join<Course, Category> categoriesJoin = root.join("categories");
            // Add a predicate to check if the category's ID is in the provided list
            return categoriesJoin.get("id").in(categoryIds);
        };
    }

    /**
     * Creates a Specification to search for a text term across multiple fields
     * (title, subtitle, description, and category name).
     *
     * @param searchTerm The text term to search for.
     * @return A Specification for text-based searching.
     */
    public static Specification<Course> textContains(String searchTerm) {
        return (root, query, criteriaBuilder) -> {
            String likePattern = "%" + searchTerm.toLowerCase() + "%";

            // Predicates for Course's own fields
            Predicate titleMatch = criteriaBuilder.like(criteriaBuilder.lower(root.get("title")), likePattern);
            Predicate subtitleMatch = criteriaBuilder.like(criteriaBuilder.lower(root.get("subtitle")), likePattern);
            Predicate descriptionMatch = criteriaBuilder.like(criteriaBuilder.lower(root.get("description")), likePattern);

            // Predicate for Category name
            // Ensure the join is performed, or reused if already joined
            Join<Course, Category> categoriesJoin = root.join("categories");
            Predicate categoryNameMatch = criteriaBuilder.like(criteriaBuilder.lower(categoriesJoin.get("name")), likePattern);

            // Combine all predicates with OR
            return criteriaBuilder.or(titleMatch, subtitleMatch, descriptionMatch, categoryNameMatch);
        };
    }

    /**
     * Creates a Specification to filter courses by their status.
     *
     * @param status The CourseStatus to filter by.
     * @return A Specification for filtering by status.
     */
    public static Specification<Course> hasStatus(CourseStatus status) {
        return (root, query, criteriaBuilder) ->
                criteriaBuilder.equal(root.get("status"), status);
    }

    /**
     * Combines multiple optional specifications into a single Specification.
     * This method orchestrates the filtering and searching logic.
     *
     * @param categoryIds Optional list of category IDs for filtering.
     * @param searchTerm  Optional search term for text-based search.
     * @param status      Optional CourseStatus to filter by.
     * @return A combined Specification.
     */
    public static Specification<Course> filterAndSearch(List<Long> categoryIds, String searchTerm, CourseStatus status) {
        Specification<Course> combinedSpec = Specification.where(null); // Start with an empty (true) specification

        // If categoryIds list is provided and not empty, add the category filter
        if (categoryIds != null && !categoryIds.isEmpty()) {
            combinedSpec = combinedSpec.and(hasCategoryIds(categoryIds));
        }

        // If searchTerm is provided and not empty, add the text search filter
        if (StringUtils.hasText(searchTerm)) {
            combinedSpec = combinedSpec.and(textContains(searchTerm));
        }

        // If status is provided, add the status filter
        if (status != null) {
            combinedSpec = combinedSpec.and(hasStatus(status));
        }

        return combinedSpec;
    }
}