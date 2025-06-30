package com.phegonedu.section.service;

import com.phegonedu.auth_user.entity.User;
import com.phegonedu.auth_user.service.UserService;
import com.phegonedu.course.entity.Course;
import com.phegonedu.course.repo.CourseRepository;
import com.phegonedu.exceptions.BadRequestException;
import com.phegonedu.exceptions.NotFoundException;
import com.phegonedu.exceptions.UnauthorizedAccessException;
import com.phegonedu.lecture.repo.LectureRepository;
import com.phegonedu.response.Response;
import com.phegonedu.section.dto.SectionDTO;
import com.phegonedu.section.entity.Section;
import com.phegonedu.section.repo.SectionRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.modelmapper.ModelMapper;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class SectionServiceImpl implements SectionService {


    private final SectionRepository sectionRepository;
    private final CourseRepository courseRepository;
    private final LectureRepository lectureRepository;
    private final ModelMapper modelMapper;
    private final UserService userService;


    @Override
    // Create a new section
    public Response<SectionDTO> createSection(SectionDTO sectionDTO) {
        User currentUser = userService.getCurrentLoggedInUser();

        // Fetch the course
        Course course = courseRepository.findById(sectionDTO.getCourseId())
                .orElseThrow(() -> new EntityNotFoundException("Course not found with id: " + sectionDTO.getCourseId()));

        User instructor = course.getInstructor();

        // Check if the current instructor is the same as the instructor of the course
        if (!currentUser.getId().equals(instructor.getId())) {
            throw new UnauthorizedAccessException("You are not authorized to modify this course.");
        }

        // Calculate the next position for the new section
        Integer nextPosition = sectionRepository.findMaxPositionByCourseId(course.getId())
                .map(maxPosition -> maxPosition + 1) // Increment the max position by 1
                .orElse(1); // If no sections exist, start with position 1

        // Map DTO to entity

        Section section = new Section();
        section.setTitle(sectionDTO.getTitle());
        section.setDescription(sectionDTO.getDescription());
        section.setCourse(course);
        section.setPosition(nextPosition);// Set the calculated position

        // Save the section
        sectionRepository.save(section);

        return Response.<SectionDTO>builder()
                .statusCode(HttpStatus.CREATED.value())
                .message("Section created successfully")
                .build();
    }


    @Override
    // Get a section by ID
    public Response<SectionDTO> getSectionById(Long id) {
        Section section = sectionRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Section not found with id: " + id));

        SectionDTO sectionDTO = modelMapper.map(section, SectionDTO.class);
        return Response.<SectionDTO>builder()
                .statusCode(HttpStatus.OK.value())
                .message("Section retrieved successfully")
                .data(sectionDTO)
                .build();
    }


    @Override
    // Update a section
    public Response<SectionDTO> updateSection(SectionDTO sectionDTO) {

        User currentUser = userService.getCurrentLoggedInUser();

        Section existingSection = sectionRepository.findById(sectionDTO.getId())
                .orElseThrow(() -> new EntityNotFoundException("Section not found with id: " + sectionDTO.getId()));

        User instructor = existingSection.getCourse().getInstructor();


        // Check if the current instructor is the same as the instructor of the course
        if (!currentUser.getId().equals(instructor.getId())) {
            throw new UnauthorizedAccessException("You are not authorized to modify this Section.");
        }


        // Update fields if they are not null
        if (sectionDTO.getTitle() != null) {
            existingSection.setTitle(sectionDTO.getTitle());
        }
        if (sectionDTO.getDescription() != null) {
            existingSection.setDescription(sectionDTO.getDescription());
        }

        // Save the updated section
        Section updatedSection = sectionRepository.save(existingSection);

        // Map entity to DTO
        SectionDTO updatedSectionDTO = modelMapper.map(updatedSection, SectionDTO.class);

        return Response.<SectionDTO>builder()
                .statusCode(HttpStatus.OK.value())
                .message("Section updated successfully")
                .data(updatedSectionDTO)
                .build();
    }


    @Override
    public Response<?> deleteSection(Long id) {

        User user = userService.getCurrentLoggedInUser();

        Section section = sectionRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Section not found with id: " + id));

        // Assuming there's a direct or indirect way to get the Course from the Section
        Course course = section.getCourse(); // Assuming Section entity has a getCourse() method

        if (course == null) {
            throw new BadRequestException("Section is not associated with any course.");
        }

        // check if they are the instructor of the course
        if (!user.getId().equals(course.getInstructor().getId())) {
            throw new UnauthorizedAccessException("You are not authorized to delete this section.");
        }

        sectionRepository.delete(section);
        return Response.builder()
                .statusCode(HttpStatus.OK.value())
                .message("Section deleted successfully")
                .build();
    }


    @Override
    public Response<List<SectionDTO>> getAllSectionsByCourseId(Long courseId) {
        List<Section> sections = sectionRepository.findByCourseId(courseId);

        List<SectionDTO> sectionDTOs = sections.stream()
                .map(section -> modelMapper.map(section, SectionDTO.class))
                .collect(Collectors.toList());

        return Response.<List<SectionDTO>>builder()
                .statusCode(HttpStatus.OK.value())
                .message("Sections retrieved successfully")
                .data(sectionDTOs)
                .build();
    }


}