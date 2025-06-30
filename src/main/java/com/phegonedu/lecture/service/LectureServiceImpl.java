package com.phegonedu.lecture.service;

import com.phegonedu.auth_user.entity.User;
import com.phegonedu.auth_user.service.UserService;
import com.phegonedu.course.entity.Course;
import com.phegonedu.exceptions.NotFoundException;
import com.phegonedu.exceptions.UnauthorizedAccessException;
import com.phegonedu.lecture.dto.LectureDTO;
import com.phegonedu.lecture.entity.Lecture;
import com.phegonedu.lecture.repo.LectureRepository;
import com.phegonedu.response.Response;
import com.phegonedu.section.entity.Section;
import com.phegonedu.section.repo.SectionRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.modelmapper.ModelMapper;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class LectureServiceImpl implements LectureService {


    private final LectureRepository lectureRepository;
    private final SectionRepository sectionRepository;
    private final ModelMapper modelMapper;
    private final UserService userService;


    @Override
    public Response<?> createLecture(LectureDTO lectureDTO) {
        // Fetch the current logged-in instructor
        User currentUser = userService.getCurrentLoggedInUser();

        // Fetch the section
        Section section = sectionRepository.findById(lectureDTO.getSectionId())
                .orElseThrow(() -> new NotFoundException("Section not found with id: " + lectureDTO.getSectionId()));

        User instructor = section.getCourse().getInstructor();

        // Check if the current instructor is the same as the instructor of the course
        if (!currentUser.getId().equals(instructor.getId())) {
            throw new UnauthorizedAccessException("You are not authorized to add lectures to this section.");
        }

        // Calculate the next position for the new lecture
        Integer nextPosition = lectureRepository.findMaxPositionBySectionId(section.getId())
                .map(maxPosition -> maxPosition + 1) // Increment the max position by 1
                .orElse(1); // If no lectures exist, start with position 1


        // Map DTO to entity
        Lecture lecture = modelMapper.map(lectureDTO, Lecture.class);
        lecture.setSection(section);
        lecture.setPosition(nextPosition); // Set the calculated position
        lecture.setCreatedAt(LocalDateTime.now());
        lecture.setUpdatedAt(LocalDateTime.now());

        // Save the lecture
        lectureRepository.save(lecture);

        // Update section's total lectures count
        int totalLectures = lectureRepository.countBySectionId(section.getId());
        section.setTotalLectures(totalLectures);
        sectionRepository.save(section);

        return Response.builder()
                .statusCode(HttpStatus.OK.value())
                .message("Lecture created successfully")
                .build();
    }

    // Get a lecture by ID
    public Response<LectureDTO> getLectureById(Long id) {
        Lecture lecture = lectureRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Lecture not found with id: " + id));

        LectureDTO lectureDTO = modelMapper.map(lecture, LectureDTO.class);
        return Response.<LectureDTO>builder()
                .statusCode(HttpStatus.OK.value())
                .message("Lecture retrieved successfully")
                .data(lectureDTO)
                .build();
    }


    @Override
    public Response<?> updateLecture(LectureDTO lectureDTO) {

        User currentUser = userService.getCurrentLoggedInUser();

        Lecture existingLecture = lectureRepository.findById(lectureDTO.getId())
                .orElseThrow(() -> new NotFoundException("Lecture not found with id: " + lectureDTO.getId()));

        // Get the section the lecture belongs to
        Section section = existingLecture.getSection();
        if (section == null) {
            throw new NotFoundException("Lecture is not associated with any section.");
        }

        // Get the course the section belongs to
        Course course = section.getCourse();
        if (course == null) {
            throw new NotFoundException("Section is not associated with any course.");
        }

        // Check if the current user is the instructor of the course
        if (!currentUser.getId().equals(course.getInstructor().getId())) {
            throw new UnauthorizedAccessException("You are not authorized to update this lecture as you are not the instructor of the associated course.");
        }


        // Update fields if they are not null
        if (lectureDTO.getTitle() != null) {
            existingLecture.setTitle(lectureDTO.getTitle());
        }
        if (lectureDTO.getDescription() != null) {
            existingLecture.setDescription(lectureDTO.getDescription());
        }
        if (lectureDTO.getContentType() != null) {
            existingLecture.setContentType(lectureDTO.getContentType());
        }

        if (lectureDTO.getIsPreview() != null) {
            existingLecture.setIsPreview(lectureDTO.getIsPreview());
        }

        existingLecture.setUpdatedAt(LocalDateTime.now());

        // Save the updated lecture
        lectureRepository.save(existingLecture);

        return Response.builder()
                .statusCode(HttpStatus.OK.value())
                .message("Lecture updated successfully")
                .build();
    }


    @Override
    public Response<?> deleteLecture(Long id) {
        User currentUser = userService.getCurrentLoggedInUser();

        Lecture lecture = lectureRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Lecture not found with id: " + id));

        // Get the section the lecture belongs to
        Section section = lecture.getSection();
        if (section == null) {
            throw new NotFoundException("Lecture is not associated with any section.");
        }

        // Get the course the section belongs to
        Course course = section.getCourse();
        if (course == null) {
            throw new NotFoundException("Section is not associated with any course.");
        }

        // Check if the current user is the instructor of the course
        if (!currentUser.getId().equals(course.getInstructor().getId())) {
            throw new UnauthorizedAccessException("You are not authorized to delete this lecture as you are not the instructor of the associated course.");
        }

        lectureRepository.delete(lecture);
        return Response.builder()
                .statusCode(HttpStatus.OK.value())
                .message("Lecture deleted successfully")
                .build();
    }


    @Override
    public Response<List<LectureDTO>> getAllLecturesBySectionId(Long sectionId) {
        List<Lecture> lectures = lectureRepository.findBySectionId(sectionId);
        List<LectureDTO> lectureDTOs = lectures.stream()
                .map(lecture -> modelMapper.map(lecture, LectureDTO.class))
                .collect(Collectors.toList());

        return Response.<List<LectureDTO>>builder()
                .statusCode(HttpStatus.OK.value())
                .message("Lectures retrieved successfully")
                .data(lectureDTOs)
                .build();
    }

}