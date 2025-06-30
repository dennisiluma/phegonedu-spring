package com.phegonedu.resource.controller;

import com.phegonedu.enums.ResourceType;
import com.phegonedu.resource.dtos.ResourceDTO;
import com.phegonedu.resource.services.ResourceService;
import com.phegonedu.response.Response;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/resources")
@RequiredArgsConstructor
@Slf4j
public class ResourceController {

    private final ResourceService resourceService;

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Response<ResourceDTO>> uploadResource(
            @RequestParam("lectureId") Long lectureId,
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "title", required = false) String title,
            @RequestParam(value = "description", required = false) String description,
            @RequestParam(value = "resourceType", required = false) ResourceType resourceType) {

        log.info("Received upload request for lectureId: {}, title: {}, resourceType: {}", lectureId, title, resourceType);
        // The service layer now handles all error responses within the 'Response' object
        Response<ResourceDTO> response = null;
        try {
            response = resourceService.uploadLectureResource(lectureId, file, title, description, resourceType);
        } catch (Exception e) {
            // Catch any unexpected exceptions not handled by the service and wrap them
            log.error("Unexpected error in controller during resource upload: {}", e.getMessage(), e);
            response = Response.<ResourceDTO>builder()
                    .statusCode(org.springframework.http.HttpStatus.INTERNAL_SERVER_ERROR.value())
                    .message("An unexpected error occurred: " + e.getMessage())
                    .build();
        }
        return ResponseEntity.status(response.getStatusCode()).body(response);
    }

    @GetMapping("/lecture/{lectureId}")
    public ResponseEntity<Response<List<ResourceDTO>>> getResourcesForLecture(@PathVariable Long lectureId) {
        log.info("Fetching resources for lecture ID: {}", lectureId);
        Response<List<ResourceDTO>> response = resourceService.getResourcesByLectureId(lectureId);
        return ResponseEntity.status(response.getStatusCode()).body(response);
    }

    @DeleteMapping("/{resourceId}")
    public ResponseEntity<Response<?>> deleteResource(@PathVariable Long resourceId) {
        log.info("Deleting resource with ID: {}", resourceId);
        Response<?> response = resourceService.deleteResource(resourceId);
        return ResponseEntity.status(response.getStatusCode()).body(response);
    }
}