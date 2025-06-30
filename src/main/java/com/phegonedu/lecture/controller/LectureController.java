package com.phegonedu.lecture.controller;

import com.phegonedu.lecture.dto.LectureDTO;
import com.phegonedu.lecture.service.LectureService;
import com.phegonedu.response.Response;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/lectures")
@RequiredArgsConstructor
public class LectureController {

    private final LectureService lectureService;

    // Create a new lecture
    @PostMapping
    @PreAuthorize("hasAuthority('INSTRUCTOR')")
    public ResponseEntity<Response<?>> createLecture(@RequestBody LectureDTO lectureDTO) {
        System.out.println("CREATE LECTURE CALLED");
        return ResponseEntity.ok(lectureService.createLecture(lectureDTO));
    }

    // Get a lecture by ID
    @GetMapping("/{id}")
    public ResponseEntity<Response<LectureDTO>> getLectureById(@PathVariable Long id) {
        return ResponseEntity.ok(lectureService.getLectureById(id));
    }

    // Update a lecture
    @PutMapping
    @PreAuthorize("hasAuthority('INSTRUCTOR')")
    public ResponseEntity<Response<?>> updateLecture(
            @RequestBody LectureDTO lectureDTO) {
        return ResponseEntity.ok(lectureService.updateLecture(lectureDTO));
    }

    // Delete a lecture
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('INSTRUCTOR')")
    public ResponseEntity<Response<?>> deleteLecture(@PathVariable Long id) {
        return ResponseEntity.ok(lectureService.deleteLecture(id));
    }


    @GetMapping("/section/{sectionId}")
    public ResponseEntity<Response<List<LectureDTO>>> getAllLecturesBySectionId(@PathVariable Long sectionId) {
        return ResponseEntity.ok(lectureService.getAllLecturesBySectionId(sectionId));
    }


}