package com.phegon.lunchpad.controller;

import com.phegon.lunchpad.dto.AssessmentRequest;
import com.phegon.lunchpad.dto.LunchpadStudentDTO;
import com.phegon.lunchpad.service.LunchpadService;
import com.phegon.response.Response;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

@RestController
@RequestMapping("/api/lunchpad")
@RequiredArgsConstructor
@Slf4j
public class LunchpadController {

    private final LunchpadService lunchpadService;

    @PostMapping("/assessment")
    public ResponseEntity<Response<LunchpadStudentDTO>> submitAssessment(
            @Valid @RequestBody AssessmentRequest request) {
        log.info("Received assessment submission request for: {}", request.getEmail());
        
        LunchpadStudentDTO response = lunchpadService.submitAssessment(request);
        
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Response.<LunchpadStudentDTO>builder()
                        .statusCode(HttpStatus.CREATED.value())
                        .message("Assessment submitted successfully")
                        .data(response)
                        .build());
    }


    // KEEP THIS: For loading a specific profile directly via its unique database ID
    @GetMapping("/candidates/{id}")
    public ResponseEntity<Response<LunchpadStudentDTO>> getCandidateById(@PathVariable Long id) {
        log.info("Fetching candidate by ID: {}", id);
        LunchpadStudentDTO candidate = lunchpadService.getCandidateById(id);

        return ResponseEntity.ok(Response.<LunchpadStudentDTO>builder()
                .statusCode(HttpStatus.OK.value())
                .message("Candidate retrieved successfully")
                .data(candidate)
                .build());
    }

    // KEEP AND USE THIS: Your ultimate all-in-one search engine
    @GetMapping("/candidates/search")
    public ResponseEntity<Response<Page<LunchpadStudentDTO>>> searchCandidates(
            @RequestParam String query,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "200") int size) {

        log.info("Searching candidates across name, email, track, and WhatsApp for: {}", query);

        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        Page<LunchpadStudentDTO> results = lunchpadService.searchCandidates(query, pageable);

        return ResponseEntity.ok(Response.<Page<LunchpadStudentDTO>>builder()
                .statusCode(HttpStatus.OK.value())
                .message("Search completed successfully")
                .data(results)
                .build());
    }




    @GetMapping("/candidates")
    public ResponseEntity<Response<Page<LunchpadStudentDTO>>> getAllCandidates(
            @PageableDefault(page = 0, size = 200, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {

        log.info("Fetching all candidates - pageable: {}", pageable);

        Page<LunchpadStudentDTO> candidates = lunchpadService.getAllCandidates(pageable);

        return ResponseEntity.ok(Response.<Page<LunchpadStudentDTO>>builder()
                .statusCode(HttpStatus.OK.value())
                .message("Candidates retrieved successfully")
                .data(candidates)
                .build());
    }


    @GetMapping("/stats")
    public ResponseEntity<Response<Object>> getStatistics() {
        log.info("Fetching assessment statistics");
        
        Object stats = lunchpadService.getStatistics();
        
        return ResponseEntity.ok(Response.builder()
                .statusCode(HttpStatus.OK.value())
                .message("Statistics retrieved successfully")
                .data(stats)
                .build());
    }


    @GetMapping("/count")
    public ResponseEntity<Response<Long>> getSubmissionCount(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate, //2026-06-13
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {

        log.info("Fetching submission count between {} and {}", startDate, endDate);

        // Convert LocalDate to LocalDateTime to cover the full time range of those days
        LocalDateTime startDateTime = startDate.atStartOfDay(); // e.g., 2026-06-13T00:00:00
        LocalDateTime endDateTime = endDate.atTime(LocalTime.MAX); // e.g., 2026-06-13T23:59:59.999999

        long count = lunchpadService.getSubmissionCountBetween(startDateTime, endDateTime);

        return ResponseEntity.ok(Response.<Long>builder()
                .statusCode(HttpStatus.OK.value())
                .message("Count retrieved successfully")
                .data(count)
                .build());
    }
}