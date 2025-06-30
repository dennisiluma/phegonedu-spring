package com.phegonedu.storage.service;

import com.phegonedu.enums.ContentType;
import com.phegonedu.response.Response;
import com.phegonedu.storage.dto.FileUploadRequest;
import org.springframework.scheduling.annotation.Async;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

public interface ContentUploadService {

    @Async
    void processUploadAsync(FileUploadRequest uploadRequest);

    Response<String> uploadContent(MultipartFile file, Long lectureId, ContentType contentType) throws IOException;


}