package com.phegon.storage.service;

import com.phegon.course.repo.CourseRepository;
import com.phegon.enums.ContentType;
import com.phegon.exceptions.BadRequestException;
import com.phegon.exceptions.NotFoundException;
import com.phegon.lecture.entity.Lecture;
import com.phegon.lecture.repo.LectureRepository;
import com.phegon.response.Response;
import com.phegon.section.repo.SectionRepository;
import com.phegon.storage.dto.FileUploadRequest;
import com.phegon.storage.dto.VideoUploadResult;
import com.phegon.utils.CourseDurationCalculator;
import com.phegon.utils.FFmpegLogSilencer;
import com.phegon.utils.SectionDurationCalculator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bytedeco.javacv.FFmpegFrameGrabber;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.util.UUID;


@RequiredArgsConstructor
@Slf4j
@Service
public class ContentUploadServiceImpl implements ContentUploadService {

    private final VideoStorageService videoStorageService;
    private final FileStorageService cloudFileStorageService;

    private final LectureRepository lectureRepository;
    private final CourseRepository courseRepository;
    private final SectionRepository sectionRepository;


    @Async
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    @Override
    public void processUploadAsync(FileUploadRequest uploadRequest) {
        log.info("Inside ContentUploadServiceImpl processUploadAsync()");
        try {
            // Convert to MultipartFile
            MultipartFile file = new InMemoryMultipartFile(
                    "file",
                    uploadRequest.getOriginalFilename(),
                    uploadRequest.getContentType(),
                    uploadRequest.getFileBytes()
            );

            // Process upload
            Response<String> response = uploadContent(file, uploadRequest.getLectureId(), uploadRequest.getContentTypeEnum());

            log.info("Upload completed for lecture {}: {}",
                    uploadRequest.getLectureId(), response.getMessage());

        } catch (Exception e) {
            log.error("Upload failed for lecture {}: {}",
                    uploadRequest.getLectureId(), e.getMessage());
            // TODO: Add notification logic here to notify of upload failure
        }
    }


    //    @Override
    public Response<String> uploadContent(MultipartFile file, Long lectureId, ContentType contentType) {

        log.info("Inside ContentUploadServiceImpl uploadContent()");

        if (file.isEmpty()) throw new BadRequestException("File is empty");

        Lecture lecture = lectureRepository.findById(lectureId)
                .orElseThrow(() -> new NotFoundException("Lecture not found"));


        // Delete existing lecture from storage
        if (lecture.getContentUrl() != null && !lecture.getContentUrl().isBlank()) {
            try {
                log.info("Existing lecture url is: {}", lecture.getContentUrl());
                cloudFileStorageService.deleteFileByUrl(lecture.getContentUrl());
            } catch (Exception e) {
                log.warn("Could not delete old file: {}", e.getMessage());
            }
        }

        String keyName = generateFileName(file, contentType);
        Duration duration = null;
        URL uploadedUrl;
        String videoId = null;
        VideoUploadResult videoUploadResult;

        try {
            if (contentType == ContentType.VIDEO) {
                try {
                    duration = getVideoDuration(file.getInputStream());
                } catch (Exception e) {
                    log.warn("Could not extract video duration");
                }
                videoUploadResult = videoStorageService.uploadVideo(keyName, file);
                uploadedUrl = videoUploadResult.getPlaybackUrl();
                videoId = videoUploadResult.getCloudflareVideoId();
            } else {
                uploadedUrl = cloudFileStorageService.uploadFile(keyName, file);
            }

        } catch (Exception e) {
            throw new BadRequestException("Upload failed: " + e.getMessage());
        }

        //TODO: if cloudflare save the uuid and duration from videoUploadResult

        // Update DB
        lecture.setContentUrl(uploadedUrl.toString());
        lecture.setContentType(contentType);
        lecture.setDuration(duration);
        lecture.setVideoId(videoId);
        lecture.setDurationString(formatDuration(duration));
        Lecture saved = lectureRepository.save(lecture);

        if (contentType == ContentType.VIDEO && saved.getSection() != null) {
            CourseDurationCalculator.updateCourseDuration(saved.getSection().getCourse(), courseRepository);
            SectionDurationCalculator.updateSectionDuration(saved.getSection(), sectionRepository);
        }

        return Response.<String>builder()
                .statusCode(HttpStatus.OK.value())
                .message("Content uploaded successfully")
                .data(uploadedUrl.toString())
                .build();
    }


    private String generateFileName(MultipartFile file, ContentType contentType) {
        String prefix = contentType == ContentType.VIDEO ? "lectures/" : "files/";
        String originalFilename = file.getOriginalFilename();

        // Add a check for null or empty originalFilename
        if (originalFilename == null || originalFilename.isEmpty()) {
            originalFilename = "untitled_file"; // Provide a default if no original name
        }

        // Chain the replacements - replace spaces with underscores first
        String cleanedFilename = originalFilename
                .replaceAll("\\s+", "_")          // Replace all spaces with underscores
                .replaceAll("[^a-zA-Z0-9._-]", "_") // Replace other special characters
                .replaceAll("_{2,}", "_")         // Replace multiple underscores with single
                .replaceAll("^_|_$", "");         // Remove leading/trailing underscores

        // Ensure cleanedFilename is not empty in case all characters were removed
        if (cleanedFilename.isEmpty()) {
            cleanedFilename = "sanitized_file";
        }

        String uniqueId = UUID.randomUUID().toString();
        return prefix + uniqueId + "_" + cleanedFilename;
    }

    private Duration getVideoDuration(InputStream videoStream) {

        log.info("inside getVideoDuration()");
        FFmpegLogSilencer.silence();

        Path tempFile = null;
        FFmpegFrameGrabber grabber = null;

        try {
            tempFile = Files.createTempFile("video", ".mp4");
            Files.copy(videoStream, tempFile, StandardCopyOption.REPLACE_EXISTING);

            grabber = new FFmpegFrameGrabber(tempFile.toFile());
            grabber.setOption("loglevel", "quiet");
            grabber.start();

            long microseconds = grabber.getLengthInTime();
            return Duration.ofMillis(microseconds / 1000);

        } catch (Exception e) {
            log.error("Error extracting video duration: {}", e.getMessage());
        } finally {
            try {
                if (grabber != null) {
                    grabber.stop();
                    grabber.close();
                }
            } catch (Exception e) {
                log.warn("Failed to close FFmpegFrameGrabber: {}", e.getMessage());
            }

            if (tempFile != null) {
                try {
                    Files.deleteIfExists(tempFile);
                } catch (IOException ignored) {
                }
            }
        }
        return null;
    }


    private static String formatDuration(Duration duration) {
        if (duration == null) return "N/A";

        long hours = duration.toHours();
        long minutes = duration.toMinutesPart();
        long seconds = duration.toSecondsPart();

        if (hours > 0) {
            return String.format("%dh %02dm", hours, minutes);
        } else if (minutes > 0) {
            return String.format("%dm %02ds", minutes, seconds);
        } else {
            return String.format("%ds", seconds);
        }
    }
}
