package com.phegon.category.repo;

import com.phegon.category.entity.Category;
import com.phegon.course.entity.Course;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface CategoryRepository extends JpaRepository<Category, Long> {

    Optional<Category> findByName(String name);

    // JPQL query to find all categories that have no subcategories
    @Query("SELECT c FROM Category c WHERE c.subcategories IS EMPTY")
    List<Category> findLeafCategories();


}
