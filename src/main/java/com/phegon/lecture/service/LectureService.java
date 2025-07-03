package com.phegon.lecture.service;

import com.phegon.lecture.dto.LectureDTO;
import com.phegon.response.Response;

import java.util.List;

public interface LectureService {

    Response<?> createLecture(LectureDTO lectureDTO);

    Response<?> updateLecture(LectureDTO lectureDTO);

    Response<LectureDTO> getLectureById(Long id);

    Response<?> deleteLecture(Long id);

    Response<List<LectureDTO>> getAllLecturesBySectionId(Long sectionId);
}