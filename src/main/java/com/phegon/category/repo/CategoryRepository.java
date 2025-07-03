package com.phegon.category.repo;

import com.phegon.category.entity.Category;
import com.phegon.course.entity.Course;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface CategoryRepository extends JpaRepository<Category, Long> {

    Optional<Category> findByName(String name); // Find a category by name

    //List<Category> findAllById(Iterable<Long> ids);

    //    @Query("SELECT c.courses FROM Category c WHERE c.id = :categoryId")
    @Query("SELECT course FROM Course course JOIN course.categories cat WHERE cat.id = :categoryId")
    Page<Course> findCoursesByCategoryId(@Param("categoryId") Long categoryId, Pageable pageable);

}
