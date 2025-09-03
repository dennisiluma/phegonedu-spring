package com.phegon.storage.cloudflare.r2;

import com.phegon.storage.dto.VideoUploadResult;
import com.phegon.storage.service.FileStorageService;
import com.phegon.storage.service.VideoStorageService;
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
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;

@Service
@RequiredArgsConstructor
@Slf4j
public class R2StorageServiceImpl implements FileStorageService, VideoStorageService {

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



    @Override
    public void deleteFileByUrl(String fileUrlOrPath) {
        log.info("Inside R2StorageServiceImpl deleteFileByUrl()");

        try {
            String keyToDelete;

            // Check if it's a full URL or just a path
            if (fileUrlOrPath.startsWith("https://")) {
                // It's a full URL - extract and decode the path
                final String BASE_DOMAIN = publicDomain+"/";

                if (!fileUrlOrPath.startsWith(BASE_DOMAIN)) {
                    log.error("Invalid URL format. Expected to start with: {}, but got: {}",
                            BASE_DOMAIN, fileUrlOrPath);
                    return;
                }

                String encodedKey = fileUrlOrPath.substring(BASE_DOMAIN.length());
                keyToDelete = URLDecoder.decode(encodedKey, StandardCharsets.UTF_8);

            } else {
                // It's already a path (already decoded) - use it directly
                keyToDelete = fileUrlOrPath;
            }

            log.info("Key to delete: {}", keyToDelete);
            deleteFile(keyToDelete);

        } catch (Exception e) {
            log.error("Failed to delete R2 object: {}, {}", fileUrlOrPath, e.getMessage());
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


