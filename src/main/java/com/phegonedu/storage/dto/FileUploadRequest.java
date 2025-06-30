package com.phegonedu.storage.dto;

import com.phegonedu.enums.ContentType;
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