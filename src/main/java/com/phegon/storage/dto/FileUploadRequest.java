package com.phegon.storage.dto;

import com.phegon.enums.ContentType;
import lombok.AllArgsConstructor;
import lombok.Data;

// DTO for file transfer
@Data
@AllArgsConstructor
public class FileUploadRequest {
    private byte[] fileBytes;
    private String originalFilename;
    private String contentType;
    private Long lectureId;
    private ContentType contentTypeEnum;
}