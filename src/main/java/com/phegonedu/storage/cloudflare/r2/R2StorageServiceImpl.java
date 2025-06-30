package com.phegonedu.storage.cloudflare.r2;

import com.phegonedu.storage.dto.VideoUploadResult;
import com.phegonedu.storage.service.CloudFileStorageService;
import com.phegonedu.storage.service.VideoStorageService;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.RemoveObjectArgs;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.net.URI;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.Callable;

@Service
@RequiredArgsConstructor
@Slf4j
public class R2StorageServiceImpl implements CloudFileStorageService, VideoStorageService {

    @Value("${r2.access-key}")
    private String accessKey;

    @Value("${r2.secret-key}")
    private String secretKey;

    @Value("${r2.endpoint}")
    private String endpoint;

    @Value("${r2.bucket}")
    private String bucket;

    @Value("${r2.public-domain}")
    private String publicDomain;

    private final MinioClient minioClient;


    @Override
    public URL uploadFile(String keyName, MultipartFile file) {
        log.info("Inside R2StorageServiceImpl uploadFile() - Uploading: {}", keyName);

        try {
            // Verify file is accessible
            if (file == null || file.isEmpty()) {
                throw new IllegalArgumentException("File is empty or null");
            }

            // Get final variables for lambda
            final String finalKeyName = keyName;
            final long fileSize = file.getSize();
            final String contentType = file.getContentType();
            final long partSize = 50 * 1024 * 1024; // 50MB part size

            // Upload with retry logic
            return executeWithRetry(() -> {
                // Create new stream for each attempt
                try (InputStream attemptStream = file.getInputStream()) {
                    minioClient.putObject(
                            PutObjectArgs.builder()
                                    .bucket(bucket)
                                    .object(finalKeyName)
                                    .stream(attemptStream, fileSize, partSize)
                                    .contentType(contentType)
                                    .build()
                    );

                    String encodedKeyName = URLEncoder.encode(finalKeyName, StandardCharsets.UTF_8)
                            .replaceAll("\\+", "%20");

                    return URI.create(publicDomain + "/" + encodedKeyName).toURL();
                }
            }, 3); // 3 retry attempts
        } catch (Exception e) {
            log.error("R2 upload failed for {}: {}", keyName, e.getMessage(), e);
            throw new RuntimeException("Failed to upload to R2: " + e.getMessage(), e);
        }
    }

    private <T> T executeWithRetry(Callable<T> action, int maxAttempts) throws Exception {
        int attempt = 0;
        Exception lastException = null;

        while (attempt < maxAttempts) {
            attempt++;
            try {
                return action.call();
            } catch (Exception e) {
                lastException = e;
                if (attempt < maxAttempts) {
                    log.warn("Upload attempt {} failed, retrying... Error: {}", attempt, e.getMessage());
                    try {
                        Thread.sleep(1000 * attempt); // Exponential backoff
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        throw ie;
                    }
                }
            }
        }
        throw lastException;
    }


//    @Override
//    public URL uploadFile(String keyName, MultipartFile file) {
//        log.info("Inside R2StorageServiceImpl uploadFile()");
//        try {
//            minioClient.putObject(
//                    PutObjectArgs.builder()
//                            .bucket(bucket)
//                            .object(keyName)
//                            .stream(file.getInputStream(), file.getSize(), -1)
//                            .contentType(file.getContentType())
//                            .build()
//            );
//
//
//            String encodedKeyName = URLEncoder.encode(keyName, StandardCharsets.UTF_8)
//                    .replaceAll("\\+", "%20"); // Replace '+' with '%20' for spaces, common for S3-like URLs
//
//            // Reconstruct the URL using the encoded keyName
//            return URI.create(publicDomain + "/" + encodedKeyName).toURL();
//
//        } catch (Exception e) {
//            log.error("R2 upload failed for {}: {}", keyName, e.getMessage());
//            throw new RuntimeException("Failed to upload to R2", e);
//        }
//    }


    @Override
    public void deleteFileByUrl(String fileUrl) {
        log.info("Inside R2StorageServiceImpl deleteFileByUrl()");
        try {
            String key = fileUrl.substring(fileUrl.indexOf(bucket) + bucket.length() + 1);
            deleteFile(key);
        } catch (Exception e) {
            log.error("Failed to delete R2 object from URL {}: {}", fileUrl, e.getMessage());
        }
    }


    @Override
    public VideoUploadResult uploadVideo(String keyName, MultipartFile file) {

        log.info("Inside R2StorageServiceImpl uploadVideo()");

        URL playbackUrl = uploadFile(keyName, file);
        return VideoUploadResult.builder()
                .playbackUrl(playbackUrl)
                .build();

    }

    @Override
    public void deleteVideo(String urlOrKey) {
        log.info("Inside R2StorageServiceImpl deleteVideo()");
        deleteFileByUrl(urlOrKey);
    }


    public void deleteFile(String keyName) {
        log.info("Inside R2StorageServiceImpl deleteFile()");
        try {
            minioClient.removeObject(RemoveObjectArgs.builder()
                    .bucket(bucket)
                    .object(keyName)
                    .build());
            log.info("File {} deleted from R2 bucket {}", keyName, bucket);
        } catch (Exception e) {
            log.error("Failed to delete R2 object {}: {}", keyName, e.getMessage());
        }
    }


}


