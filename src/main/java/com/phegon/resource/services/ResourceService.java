package com.phegon.resource.services;

import com.phegon.enums.ResourceType;
import com.phegon.resource.dtos.ResourceDTO;
import com.phegon.response.Response;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface ResourceService {

    Response<ResourceDTO> uploadLectureResource(Long lectureId, MultipartFile file, String title,
                                                String description, ResourceType resourceTypeString);

    Response<?> deleteResource(Long resourceId);

    Response<List<ResourceDTO>> getResourcesByLectureId(Long lectureId);
}