package com.phegonedu.storage.service;

import com.phegonedu.storage.dto.VideoUploadResult;
import org.springframework.web.multipart.MultipartFile;

public interface VideoStorageService {
    VideoUploadResult uploadVideo(String keyName, MultipartFile file);

    void deleteVideo(String urlOrKey);
//    Mono<Void> deleteVideoReactive(String urlOrKey);

}
