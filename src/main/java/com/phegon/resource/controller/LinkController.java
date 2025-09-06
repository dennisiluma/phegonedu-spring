package com.phegon.resource.controller;

import com.phegon.resource.dtos.LinkDTO;
import com.phegon.resource.services.LinkService;
import com.phegon.response.Response;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;

import java.util.List;

@RestController
@RequestMapping("/api/links")
@RequiredArgsConstructor
@Slf4j
public class LinkController {

    private final LinkService linkService;

    @PostMapping
    public ResponseEntity<Response<LinkDTO>> addLinkToLecture(@RequestBody @Valid LinkDTO linkDTO) {
        log.info("Adding link with title '{}' to lecture ID: {}", linkDTO.getTitle(), linkDTO.getLectureId());
        Response<LinkDTO> response = linkService.addLinkToLecture(linkDTO);
        return ResponseEntity.status(response.getStatusCode()).body(response);
    }

    @GetMapping("/lecture/{lectureId}")
    public ResponseEntity<Response<List<LinkDTO>>> getLinksForLecture(@PathVariable Long lectureId) {
        log.info("Fetching links for lecture ID: {}", lectureId);
        Response<List<LinkDTO>> response = linkService.getLinksByLectureId(lectureId);
        return ResponseEntity.status(response.getStatusCode()).body(response);
    }

    @DeleteMapping("/{linkId}")
    public ResponseEntity<Response<?>> deleteLink(@PathVariable Long linkId) {
        log.info("Deleting link with ID: {}", linkId);
        Response<?> response = linkService.deleteLink(linkId);
        return ResponseEntity.status(response.getStatusCode()).body(response);
    }
}