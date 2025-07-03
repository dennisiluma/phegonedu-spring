package com.phegon.storage.service;

import com.phegon.storage.dto.VideoUploadResult;
import org.springframework.web.multipart.MultipartFile;

public interface VideoStorageService {
    VideoUploadResult uploadVideo(String keyName, MultipartFile file);

    void deleteVideo(String urlOrKey);
//    Mono<Void> deleteVideoReactive(String urlOrKey);

}
