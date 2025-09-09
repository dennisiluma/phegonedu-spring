package com.phegon.resource.repo;// package com.phegon.link.repo;

import com.phegon.resource.entity.Link;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface LinkRepository extends JpaRepository<Link, Long> {
    List<Link> findByLectureId(Long lectureId);
}