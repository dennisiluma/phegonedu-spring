package com.phegonedu.resource.repo;

import com.phegonedu.resource.entity.Resource;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;


public interface ResourceRepository extends JpaRepository<Resource, Long> {

    List<Resource> findByLectureId(Long lectureId);
}

