package com.phegonedu.review.repositories;

import com.phegonedu.auth_user.entity.User;
import com.phegonedu.course.entity.Course;
import com.phegonedu.review.entity.Review;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ReviewRepository extends JpaRepository<Review, Long> {

    List<Review> findByCourseIdOrderByIdDesc(Long courseId);

    @Query("SELECT AVG(r.rating) FROM Review r WHERE r.course.id = :courseId")
    Double averageRatingByCourseId(@Param("courseId") Long courseId);

    Optional<Review> findByUserAndCourse(User user, Course course);


    @Query("SELECT AVG(r.rating) FROM Review r WHERE r.course.id = :courseId")
    Double findAverageRatingByCourseId(@Param("courseId") Long courseId);

    Integer countByCourseId(Long courseId);


    @Query("SELECT CASE WHEN COUNT(r) > 0 THEN TRUE ELSE FALSE END FROM Review r WHERE r.user = :user AND r.course.id = :courseId")
    Boolean existsByUserAndCourseId(@Param("user") User user, @Param("courseId") Long courseId);

}