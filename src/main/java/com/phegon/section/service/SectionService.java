package com.phegon.section.service;

import com.phegon.response.Response;
import com.phegon.section.dto.SectionDTO;

import java.util.List;

public interface SectionService {
    Response<SectionDTO> createSection(SectionDTO sectionDTO);

    Response<SectionDTO> updateSection(SectionDTO sectionDTO);

    Response<SectionDTO> getSectionById(Long id);

    Response<?> deleteSection(Long id);

    Response<List<SectionDTO>> getAllSectionsByCourseId(Long courseId);

}