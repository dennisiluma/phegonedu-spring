package com.phegonedu.course.service;

import com.phegonedu.category.entity.Category;
import com.phegonedu.course.entity.Course;
import com.phegonedu.enums.CourseStatus;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

public class CourseSpecifications {

    /**
     * Creates a Specification to filter courses by a specific category ID.
     * Joins with the 'categories' collection in the Course entity.
     *
     * @param categoryId The ID of the category to filter by.
     * @return A Specification for filtering by category ID.
     */
    public static Specification<Course> hasCategoryId(Long categoryId) {
        return (root, query, criteriaBuilder) -> {
            // Join the categories collection of the Course entity
            Join<Course, Category> categoriesJoin = root.join("categories");
            // Add a predicate to check if the category's ID matches the given categoryId
            return criteriaBuilder.equal(categoriesJoin.get("id"), categoryId);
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
     * @param categoryId Optional category ID for filtering.
     * @param searchTerm Optional search term for text-based search.
     * @return A combined Specification.
     */
    public static Specification<Course> filterAndSearch(Long categoryId, String searchTerm, CourseStatus status) {
        Specification<Course> combinedSpec = Specification.where(null); // Start with an empty (true) specification

        // If categoryId is provided, add the category filter
        if (categoryId != null) {
            combinedSpec = combinedSpec.and(hasCategoryId(categoryId));
        }

        // If searchTerm is provided and not empty, add the text search filter
        if (searchTerm != null && !searchTerm.trim().isEmpty()) {
            combinedSpec = combinedSpec.and(textContains(searchTerm.trim()));
        }

        // If status is provided, add the status filter
        if (status != null) { // <--- New condition
            combinedSpec = combinedSpec.and(hasStatus(status));
        }

        return combinedSpec;
    }
}