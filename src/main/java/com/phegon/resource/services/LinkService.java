package com.phegon.resource.services;// package com.phegon.link.services;

import com.phegon.resource.dtos.LinkDTO;
import com.phegon.response.Response;

import java.util.List;

public interface LinkService {
    Response<LinkDTO> addLinkToLecture(LinkDTO linkDTO);
    Response<List<LinkDTO>> getLinksByLectureId(Long lectureId);
    Response<?> deleteLink(Long linkId);
}