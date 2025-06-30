package com.phegonedu.section.controller;

import com.phegonedu.response.Response;
import com.phegonedu.section.dto.SectionDTO;
import com.phegonedu.section.service.SectionService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/sections")
@RequiredArgsConstructor
public class SectionController {

    private final SectionService sectionService;

    @GetMapping("/course/{courseId}")
    public ResponseEntity<Response<List<SectionDTO>>> getAllSectionsByCourseId(@PathVariable Long courseId) {
        return ResponseEntity.ok(sectionService.getAllSectionsByCourseId(courseId));
    }

    // Create a new section
    @PostMapping
    @PreAuthorize("hasAuthority('INSTRUCTOR')")
    public ResponseEntity<Response<SectionDTO>> createSection(@RequestBody SectionDTO sectionDTO) {
        System.out.println("CREATE SECTION CALLED");
        return ResponseEntity.ok(sectionService.createSection(sectionDTO));
    }

    // Get a section by ID
    @GetMapping("/{id}")
    public ResponseEntity<Response<SectionDTO>> getSectionById(@PathVariable Long id) {
        return ResponseEntity.ok(sectionService.getSectionById(id));
    }

    // Update a section
    @PutMapping
    @PreAuthorize("hasAuthority('INSTRUCTOR')")
    public ResponseEntity<Response<SectionDTO>> updateSection(
            @RequestBody SectionDTO sectionDTO) {
        return ResponseEntity.ok(sectionService.updateSection(sectionDTO));
    }


    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('INSTRUCTOR')")
    public ResponseEntity<Response<?>> deleteSection(@PathVariable Long id) {
        return ResponseEntity.ok(sectionService.deleteSection(id));
    }
}