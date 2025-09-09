package com.phegon.resource.controller;

import com.phegon.resource.dtos.LinkDTO;
import com.phegon.resource.services.LinkService;
import com.phegon.response.Response;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/links")
@RequiredArgsConstructor
@Slf4j
public class LinkController {

    private final LinkService linkService;

    @PostMapping
    public ResponseEntity<Response<LinkDTO>> addLinkToLecture(@RequestBody @Valid LinkDTO linkDTO) {
        return ResponseEntity.ok(linkService.addLinkToLecture(linkDTO));
    }

    @GetMapping("/lecture/{lectureId}")
    public ResponseEntity<Response<List<LinkDTO>>> getLinksForLecture(@PathVariable Long lectureId) {
        return ResponseEntity.ok(linkService.getLinksByLectureId(lectureId));
    }

    @DeleteMapping("/{linkId}")
    public ResponseEntity<Response<?>> deleteLink(@PathVariable Long linkId) {
        return ResponseEntity.ok(linkService.deleteLink(linkId));
    }
}