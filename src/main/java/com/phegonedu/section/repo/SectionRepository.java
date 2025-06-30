package com.phegonedu.section.repo;

import com.phegonedu.section.entity.Section;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface SectionRepository extends JpaRepository<Section, Long> {

    List<Section> findByCourseId(Long courseId);

    @Query("SELECT MAX(s.position) FROM Section s WHERE s.course.id = :courseId")
    Optional<Integer> findMaxPositionByCourseId(@Param("courseId") Long courseId);
}
