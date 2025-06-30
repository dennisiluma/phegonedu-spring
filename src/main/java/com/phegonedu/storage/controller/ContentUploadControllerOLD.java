package com.phegonedu.storage.controller;

import com.phegonedu.enums.ContentType;
import com.phegonedu.exceptions.BadRequestException;
import com.phegonedu.response.Response;
import com.phegonedu.storage.dto.FileUploadRequest;
import com.phegonedu.storage.service.ContentUploadService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;


@RestController
@RequestMapping("/api/contents")
@RequiredArgsConstructor
public class ContentUploadControllerOLD {

    private final ContentUploadService contentUploadService;

    @PostMapping("/lecture-video")
    @PreAuthorize("hasAuthority('INSTRUCTOR')")
    public ResponseEntity<Response<String>> uploadContent(
            @RequestParam Long lectureId,
            @RequestParam("file") MultipartFile file,
            @RequestParam("contentType") ContentType contentType) throws IOException {


        if (lectureId == null || lectureId < 1) {
            throw new BadRequestException("Lecture is Not Present");

        }

        // Immediate validation
        if (file.isEmpty()) {
            throw new BadRequestException("File is empty");
        }

        // Check for disallowed file types
        String contentTypeStr = file.getContentType();
        if (contentTypeStr == null) {
            throw new BadRequestException("Cannot determine file type");
        }


        // Create file transfer object
        FileUploadRequest uploadRequest = new FileUploadRequest(
                file.getBytes(),
                file.getOriginalFilename(),
                file.getContentType(),
                lectureId,
                contentType
        );

        // Start async processing
        contentUploadService.processUploadAsync(uploadRequest);

        return ResponseEntity.ok(Response.<String>builder()
                .statusCode(HttpStatus.OK.value())
                .message("Upload started - processing in background")
                .build());
    }

}