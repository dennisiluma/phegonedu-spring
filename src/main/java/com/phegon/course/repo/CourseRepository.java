package com.phegon.course.repo;

import com.phegon.auth_user.entity.User;
import com.phegon.course.entity.Course;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;


public interface CourseRepository extends JpaRepository<Course, Long>, JpaSpecificationExecutor<Course> {


    @Query("SELECT c FROM Course c WHERE " +
            "c.instructor = :instructor AND (" +
            "LOWER(c.title) LIKE LOWER(CONCAT('%', :searchTerm, '%')) OR " +
            "LOWER(c.subtitle) LIKE LOWER(CONCAT('%', :searchTerm, '%')) OR " +
            "LOWER(c.description) LIKE LOWER(CONCAT('%', :searchTerm, '%')) OR " +
            "EXISTS (SELECT cat FROM c.categories cat WHERE " +
            "LOWER(cat.name) LIKE LOWER(CONCAT('%', :searchTerm, '%')))" +
            ")")
    Page<Course> findByInstructorAndSearchTerm(@Param("instructor") User instructor,
                                               @Param("searchTerm") String searchTerm,
                                               Pageable pageable);


    // For cases where you just want all courses by an instructor without search
    Page<Course> findByInstructor(User instructor, Pageable pageable);


    @Query(value = "SELECT c FROM Course c WHERE c.status = 'LIVE' ORDER BY (SIZE(c.enrollments) + SIZE(c.reviews)) DESC")
    List<Course> findPopularCourses(Pageable pageable);


//    @Query("SELECT c FROM Course c " +
//            "LEFT JOIN c.enrollments e " +
//            "LEFT JOIN c.reviews r " +
//            "WHERE c.status = 'LIVE' " +
//            "GROUP BY c " +
//            "ORDER BY (COUNT(e) + COUNT(r)) DESC")
//    List<Course> findPopularCourses(Pageable pageable);

}
