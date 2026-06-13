package com.phegon.lunchpad.service;

import com.phegon.lunchpad.dto.AssessmentRequest;
import com.phegon.lunchpad.dto.LunchpadStudentDTO;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.LocalDateTime;

public interface LunchpadService {

    LunchpadStudentDTO submitAssessment(AssessmentRequest request);

    LunchpadStudentDTO getCandidateById(Long id);

    Page<LunchpadStudentDTO> getAllCandidates(Pageable pageable);

    Page<LunchpadStudentDTO> searchCandidates(String search, Pageable pageable);

    Object getStatistics();

    long getSubmissionCountBetween(LocalDateTime startDate, LocalDateTime endDate);

}