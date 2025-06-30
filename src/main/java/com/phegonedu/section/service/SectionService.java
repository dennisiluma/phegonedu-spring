package com.phegonedu.section.service;

import com.phegonedu.response.Response;
import com.phegonedu.section.dto.SectionDTO;

import java.util.List;

public interface SectionService {
    Response<SectionDTO> createSection(SectionDTO sectionDTO);

    Response<SectionDTO> updateSection(SectionDTO sectionDTO);

    Response<SectionDTO> getSectionById(Long id);

    Response<?> deleteSection(Long id);

    Response<List<SectionDTO>> getAllSectionsByCourseId(Long courseId);

}