package com.phegon.storage.service;

import org.springframework.web.multipart.MultipartFile;

import java.net.URL;

public interface FileStorageService {
    URL uploadFile(String keyName, MultipartFile file);
    void deleteFileByUrl(String url);


}
