package com.phegonedu.lecture.repo;

import com.phegonedu.lecture.entity.Lecture;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface LectureRepository extends JpaRepository<Lecture, Long> {

    List<Lecture> findBySectionId(Long id);

    @Query("SELECT MAX(l.position) FROM Lecture l WHERE l.section.id = :sectionId")
    Optional<Integer> findMaxPositionBySectionId(@Param("sectionId") Long sectionId);

    @Query("SELECT COUNT(l) FROM Lecture l WHERE l.section.id = :sectionId")
    int countBySectionId(@Param("sectionId") Long sectionId);

    @Query("SELECT l FROM Lecture l JOIN FETCH l.section s JOIN FETCH s.course WHERE l.id = :id")
    Optional<Lecture> findByIdWithSectionAndCourse(@Param("id") Long id);

}
