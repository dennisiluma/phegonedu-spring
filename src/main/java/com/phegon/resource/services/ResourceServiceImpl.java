package com.phegon.resource.services;

import com.phegon.auth_user.entity.User;
import com.phegon.auth_user.service.UserService;
import com.phegon.enums.ResourceType;
import com.phegon.exceptions.NotFoundException;
import com.phegon.exceptions.UnauthorizedAccessException;
import com.phegon.lecture.entity.Lecture;
import com.phegon.lecture.repo.LectureRepository;
import com.phegon.resource.dtos.ResourceDTO;
import com.phegon.resource.entity.Resource;
import com.phegon.resource.repo.ResourceRepository;
import com.phegon.response.Response;
import com.phegon.section.entity.Section;
import com.phegon.storage.service.FileStorageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.URL;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class ResourceServiceImpl implements ResourceService {


    private final ResourceRepository resourceRepository;
    private final LectureRepository lectureRepository;
    private final FileStorageService cloudFileStorageService;
    private final UserService userService;
    private final ModelMapper modelMapper;


//    @Override
//    @Transactional
//    public Response<ResourceDTO> uploadLectureResource(Long lectureId, MultipartFile file, String title, ResourceType resourceType) {
//        try {
//            log.info("Attempting to upload resource for lectureId: {}", lectureId);
//
//            // 1. Authorization Check: Ensure the current user is authorized
//            User currentUser = userService.getCurrentLoggedInUser();
//            Lecture lecture = lectureRepository.findById(lectureId)
//                    .orElseThrow(() -> new NotFoundException("Lecture not found with ID: " + lectureId));
//
//            Section section = lecture.getSection();
//            if (section == null || section.getCourse() == null || section.getCourse().getInstructor() == null) {
//                throw new IllegalStateException("Lecture, Section, or Course instructor information is incomplete.");
//            }
//
//            if (!currentUser.getId().equals(section.getCourse().getInstructor().getId())) {
//                throw new UnauthorizedAccessException("You are not authorized to add resources to this lecture.");
//            }
//
//
//            // 3. Prepare File Information storage
//            String originalFilename = Optional.ofNullable(file.getOriginalFilename()).orElse("untitled_file");
//            String fileExtension = "";
//            int lastDotIndex = originalFilename.lastIndexOf('.');
//            if (lastDotIndex > 0) {
//                fileExtension = originalFilename.substring(lastDotIndex + 1).toLowerCase();
//            }
//
//            String s3Key = "lecture-resources/" + UUID.randomUUID() + "_" + originalFilename;
//
//            // 4. Upload file to r2
//            URL fileUrl;
//            try {
//                fileUrl = cloudFileStorageService.uploadFile(s3Key, file);
//                if (fileUrl == null) {
//                    throw new RuntimeException("S3 file upload returned null URL.");
//                }
//            } catch (Exception e) {
//                log.error("Failed to upload file to S3 for lecture {}: {}", lectureId, e.getMessage(), e);
//                throw new IOException("Failed to upload file to storage: " + e.getMessage(), e);
//            }
//
//            // 5. Create and Save Resource Entity
//            Resource resource = Resource.builder()
//                    .lecture(lecture) // Crucial: Set the Lecture entity reference
//                    .title(title)
//                    .resourceType(resourceType)
//                    .fileUrl(fileUrl.toString())
//                    .fileExtension(fileExtension)
//                    .uploadedAt(LocalDateTime.now())
//                    .updatedAt(LocalDateTime.now())
//                    .build();
//
//            Resource savedResource = resourceRepository.save(resource);
//
//            log.info("Resource {} uploaded successfully for lectureId: {}", savedResource.getId(), lectureId);
//
//            return Response.<ResourceDTO>builder()
//                    .statusCode(HttpStatus.CREATED.value())
//                    .message("Resource uploaded successfully")
//                    .data(modelMapper.map(savedResource, ResourceDTO.class))
//                    .build();
//        } catch (NotFoundException | IllegalArgumentException | UnauthorizedAccessException | IllegalStateException e) {
//            log.error("Resource upload failed: {}", e.getMessage(), e);
//            return Response.<ResourceDTO>builder()
//                    .statusCode(HttpStatus.BAD_REQUEST.value()) // Use appropriate HTTP status codes
//                    .message(e.getMessage())
//                    .build();
//        } catch (IOException e) {
//            log.error("Resource upload failed due to IO error: {}", e.getMessage(), e);
//            return Response.<ResourceDTO>builder()
//                    .statusCode(HttpStatus.INTERNAL_SERVER_ERROR.value())
//                    .message("File upload failed: " + e.getMessage())
//                    .build();
//        } catch (Exception e) {
//            log.error("An unexpected error occurred during resource upload: {}", e.getMessage(), e);
//            return Response.<ResourceDTO>builder()
//                    .statusCode(HttpStatus.INTERNAL_SERVER_ERROR.value())
//                    .message("An unexpected error occurred: " + e.getMessage())
//                    .build();
//        }
//    }



    @Override
    @Transactional
    public Response<ResourceDTO> uploadLectureResource(Long lectureId, MultipartFile file, String title, ResourceType resourceType) {
        try {
            log.info("Attempting to upload resource for lectureId: {}", lectureId);

            // 1. Authorization Check: Ensure the current user is authorized
            User currentUser = userService.getCurrentLoggedInUser();
            Lecture lecture = lectureRepository.findById(lectureId)
                    .orElseThrow(() -> new NotFoundException("Lecture not found with ID: " + lectureId));

            Section section = lecture.getSection();
            if (section == null || section.getCourse() == null || section.getCourse().getInstructor() == null) {
                throw new IllegalStateException("Lecture, Section, or Course instructor information is incomplete.");
            }

            if (!currentUser.getId().equals(section.getCourse().getInstructor().getId())) {
                throw new UnauthorizedAccessException("You are not authorized to add resources to this lecture.");
            }

            // 3. Prepare File Information storage
            String originalFilename = Optional.ofNullable(file.getOriginalFilename()).orElse("untitled_file");
            String fileExtension = "";
            int lastDotIndex = originalFilename.lastIndexOf('.');

            // Extract base filename without extension
            String baseFilename = originalFilename;
            if (lastDotIndex > 0) {
                fileExtension = originalFilename.substring(lastDotIndex + 1).toLowerCase();
                baseFilename = originalFilename.substring(0, lastDotIndex);
            }

            // Clean the filename: replace spaces and special characters with underscores
            String cleanedFilename = baseFilename
                    .replaceAll("\\s+", "_")          // Replace spaces with underscores
                    .replaceAll("[^a-zA-Z0-9._-]", "_") // Replace other special characters with underscores
                    .replaceAll("_{2,}", "_")         // Replace multiple underscores with single
                    .replaceAll("^_|_$", "");         // Remove leading/trailing underscores

            // If cleaning removed everything, use a default name
            if (cleanedFilename.isEmpty()) {
                cleanedFilename = "resource";
            }

            // Reconstruct the filename with extension
            String finalFilename = cleanedFilename;
            if (!fileExtension.isEmpty()) {
                finalFilename += "." + fileExtension;
            }

            String s3Key = "lecture-resources/" + UUID.randomUUID() + "_" + finalFilename;

            // 4. Upload file to r2
            URL fileUrl;
            try {
                fileUrl = cloudFileStorageService.uploadFile(s3Key, file);
                if (fileUrl == null) {
                    throw new RuntimeException("S3 file upload returned null URL.");
                }
            } catch (Exception e) {
                log.error("Failed to upload file to S3 for lecture {}: {}", lectureId, e.getMessage(), e);
                throw new IOException("Failed to upload file to storage: " + e.getMessage(), e);
            }

            // 5. Create and Save Resource Entity
            Resource resource = Resource.builder()
                    .lecture(lecture) // Crucial: Set the Lecture entity reference
                    .title(title)
                    .resourceType(resourceType)
                    .fileUrl(fileUrl.toString())
                    .fileExtension(fileExtension)
                    .uploadedAt(LocalDateTime.now())
                    .updatedAt(LocalDateTime.now())
                    .build();

            Resource savedResource = resourceRepository.save(resource);

            log.info("Resource {} uploaded successfully for lectureId: {}", savedResource.getId(), lectureId);

            return Response.<ResourceDTO>builder()
                    .statusCode(HttpStatus.CREATED.value())
                    .message("Resource uploaded successfully")
                    .data(modelMapper.map(savedResource, ResourceDTO.class))
                    .build();
        } catch (NotFoundException | IllegalArgumentException | UnauthorizedAccessException | IllegalStateException e) {
            log.error("Resource upload failed: {}", e.getMessage(), e);
            return Response.<ResourceDTO>builder()
                    .statusCode(HttpStatus.BAD_REQUEST.value()) // Use appropriate HTTP status codes
                    .message(e.getMessage())
                    .build();
        } catch (IOException e) {
            log.error("Resource upload failed due to IO error: {}", e.getMessage(), e);
            return Response.<ResourceDTO>builder()
                    .statusCode(HttpStatus.INTERNAL_SERVER_ERROR.value())
                    .message("File upload failed: " + e.getMessage())
                    .build();
        } catch (Exception e) {
            log.error("An unexpected error occurred during resource upload: {}", e.getMessage(), e);
            return Response.<ResourceDTO>builder()
                    .statusCode(HttpStatus.INTERNAL_SERVER_ERROR.value())
                    .message("An unexpected error occurred: " + e.getMessage())
                    .build();
        }
    }

    
    @Override
    @Transactional
    public Response<?> deleteResource(Long resourceId) {
        try {
            log.info("Attempting to delete resource with ID: {}", resourceId);

            // 1. Find Resource and its associated Lecture
            Resource resource = resourceRepository.findById(resourceId)
                    .orElseThrow(() -> new NotFoundException("Resource not found with ID: " + resourceId));

            Lecture lecture = resource.getLecture();
            if (lecture == null) {
                throw new IllegalStateException("Resource is not associated with any lecture.");
            }

            // 2. Authorization Check: Only the instructor of the course can delete a resource
            User currentUser = userService.getCurrentLoggedInUser();
            Section section = lecture.getSection();
            if (section == null || section.getCourse() == null || section.getCourse().getInstructor() == null) {
                throw new IllegalStateException("Lecture, Section, or Course instructor information is incomplete for resource deletion.");
            }

            if (!currentUser.getId().equals(section.getCourse().getInstructor().getId())) {
                throw new UnauthorizedAccessException("You are not authorized to delete this resource.");
            }

            // 3. Delete from S3 first
            try {
                cloudFileStorageService.deleteFileByUrl(resource.getFileUrl());
                log.info("Resource file deleted from S3: {}", resource.getFileUrl());
            } catch (Exception e) {
                log.warn("Failed to delete file from S3 for resource {}: {}. Proceeding with database deletion.", resourceId, e.getMessage(), e);
                // Log the warning but continue to delete the DB entry to maintain data integrity
            }

            // 4. Delete from Database
            resourceRepository.delete(resource);
            log.info("Resource {} deleted from database.", resourceId);

            return Response.builder()
                    .statusCode(HttpStatus.NO_CONTENT.value()) // 204 No Content for successful deletion
                    .message("Resource deleted successfully")
                    .build();
        } catch (NotFoundException | UnauthorizedAccessException | IllegalStateException e) {
            log.error("Resource deletion failed: {}", e.getMessage(), e);
            return Response.builder()
                    .statusCode(HttpStatus.BAD_REQUEST.value()) // Using BAD_REQUEST for functional errors, adjust as needed
                    .message(e.getMessage())
                    .build();
        } catch (Exception e) {
            log.error("An unexpected error occurred during resource deletion: {}", e.getMessage(), e);
            return Response.builder()
                    .statusCode(HttpStatus.INTERNAL_SERVER_ERROR.value())
                    .message("An unexpected error occurred: " + e.getMessage())
                    .build();
        }
    }

    @Override
    @Transactional(readOnly = true)
    public Response<List<ResourceDTO>> getResourcesByLectureId(Long lectureId) {
        try {
            log.info("Fetching resources for lecture ID: {}", lectureId);


            // 1. Validate Lecture Existence (and optional authorization/enrollment checks)
            Lecture lecture = lectureRepository.findById(lectureId)
                    .orElseThrow(() -> new NotFoundException("Lecture not found with ID: " + lectureId));

            // Optional: Add authorization/enrollment checks here if needed.
            // Example: Check if the current user is an instructor of the course OR an enrolled student.
            // User currentUser = userService.getCurrentLoggedInUser();
            // if (!isInstructor(currentUser, lecture) && !isStudentEnrolled(currentUser, lecture)) {
            //      throw new UnauthorizedAccessException("You are not authorized to view resources for this lecture.");
            // }

            // 2. Fetch Resources and Map to DTOs
            List<Resource> resources = resourceRepository.findByLectureId(lectureId);
            List<ResourceDTO> resourceDTOs = resources.stream()
                    .map(resource -> modelMapper.map(resource, ResourceDTO.class))
                    .collect(Collectors.toList());

            log.info("Retrieved {} resources for lecture ID: {}", resourceDTOs.size(), lectureId);

            return Response.<List<ResourceDTO>>builder()
                    .statusCode(HttpStatus.OK.value())
                    .message("Resources retrieved successfully")
                    .data(resourceDTOs)
                    .build();
        } catch (NotFoundException | UnauthorizedAccessException e) {
            log.error("Fetching resources failed: {}", e.getMessage(), e);
            return Response.<List<ResourceDTO>>builder()
                    .statusCode(HttpStatus.NOT_FOUND.value()) // Use NOT_FOUND for resource not found, FORBIDDEN for auth
                    .message(e.getMessage())
                    .build();
        } catch (Exception e) {
            log.error("An unexpected error occurred during fetching resources for lecture {}: {}", lectureId, e.getMessage(), e);
            return Response.<List<ResourceDTO>>builder()
                    .statusCode(HttpStatus.INTERNAL_SERVER_ERROR.value())
                    .message("An unexpected error occurred: " + e.getMessage())
                    .build();
        }
    }
}