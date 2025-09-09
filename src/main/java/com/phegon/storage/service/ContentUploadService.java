package com.phegon.storage.service;

import com.phegon.storage.dto.FileUploadRequest;
import org.springframework.scheduling.annotation.Async;

public interface ContentUploadService {

    @Async
    void processUploadAsync(FileUploadRequest uploadRequest);

//    Response<String> uploadContent(MultipartFile file, Long lectureId, ContentType contentType) throws IOException;

}