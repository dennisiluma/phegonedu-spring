package com.phegonedu.storage.service;

import org.springframework.web.multipart.MultipartFile;

import java.net.URL;

public interface CloudFileStorageService {
    URL uploadFile(String keyName, MultipartFile file);

    void deleteFileByUrl(String url);


}
