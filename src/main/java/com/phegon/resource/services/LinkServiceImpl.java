package com.phegon.resource.services;// package com.phegon.link.services;

import com.phegon.auth_user.entity.User;
import com.phegon.auth_user.service.UserService;
import com.phegon.exceptions.NotFoundException;
import com.phegon.exceptions.UnauthorizedAccessException;
import com.phegon.lecture.entity.Lecture;
import com.phegon.lecture.repo.LectureRepository;
import com.phegon.resource.dtos.LinkDTO;
import com.phegon.resource.entity.Link;
import com.phegon.resource.repo.LinkRepository;
import com.phegon.response.Response;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class LinkServiceImpl implements LinkService {

    private final LinkRepository linkRepository;
    private final LectureRepository lectureRepository;
    private final UserService userService;
    private final ModelMapper modelMapper;

    @Override
    @Transactional
    public Response<LinkDTO> addLinkToLecture(LinkDTO linkDTO) {
        User currentUser = userService.getCurrentLoggedInUser();
        Lecture lecture = lectureRepository.findById(linkDTO.getLectureId())
                .orElseThrow(() -> new NotFoundException("Lecture not found with ID: " + linkDTO.getLectureId()));

        if (!currentUser.getId().equals(lecture.getSection().getCourse().getInstructor().getId())) {
            throw new UnauthorizedAccessException("You are not authorized to add a link to this lecture.");
        }

        Link link = Link.builder()
                .title(linkDTO.getTitle())
                .url(linkDTO.getUrl())
                .lecture(lecture)
                .createdAt(LocalDateTime.now())
                .build();

        Link savedLink = linkRepository.save(link);

        return Response.<LinkDTO>builder()
                .statusCode(HttpStatus.OK.value())
                .message("Link added successfully")
                .data(modelMapper.map(savedLink, LinkDTO.class))
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public Response<List<LinkDTO>> getLinksByLectureId(Long lectureId) {
        List<Link> links = linkRepository.findByLectureId(lectureId);
        List<LinkDTO> linkDTOs = links.stream()
                .map(link -> modelMapper.map(link, LinkDTO.class))
                .collect(Collectors.toList());
        
        return Response.<List<LinkDTO>>builder()
                .statusCode(HttpStatus.OK.value())
                .message("Links retrieved successfully")
                .data(linkDTOs)
                .build();
    }

    @Override
    @Transactional
    public Response<?> deleteLink(Long linkId) {
        Link link = linkRepository.findById(linkId)
                .orElseThrow(() -> new NotFoundException("Link not found with ID: " + linkId));
        
        User currentUser = userService.getCurrentLoggedInUser();
        if (!currentUser.getId().equals(link.getLecture().getSection().getCourse().getInstructor().getId())) {
            throw new UnauthorizedAccessException("You are not authorized to delete this link.");
        }
        
        linkRepository.delete(link);
        
        return Response.builder()
                .statusCode(HttpStatus.NO_CONTENT.value())
                .message("Link deleted successfully")
                .build();
    }
}