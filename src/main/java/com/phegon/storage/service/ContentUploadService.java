package com.phegon.storage.service;

import com.phegon.enums.ContentType;
import com.phegon.response.Response;
import com.phegon.storage.dto.FileUploadRequest;
import org.springframework.scheduling.annotation.Async;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

public interface ContentUploadService {

    @Async
    void processUploadAsync(FileUploadRequest uploadRequest);

//    Response<String> uploadContent(MultipartFile file, Long lectureId, ContentType contentType) throws IOException;

}