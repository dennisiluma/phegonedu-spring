package com.phegonedu.resource.services;

import com.phegonedu.enums.ResourceType;
import com.phegonedu.resource.dtos.ResourceDTO;
import com.phegonedu.response.Response;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface ResourceService {

    Response<ResourceDTO> uploadLectureResource(Long lectureId, MultipartFile file, String title,
                                                String description, ResourceType resourceTypeString);

    Response<?> deleteResource(Long resourceId);

    Response<List<ResourceDTO>> getResourcesByLectureId(Long lectureId);
}