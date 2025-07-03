//package com.phegonedu.storage.aws;
//
//import com.phegonedu.storage.service.CloudFileStorageService;
//import com.phegonedu.storage.service.VideoStorageService;
//import lombok.RequiredArgsConstructor;
//import lombok.extern.slf4j.Slf4j;
//import org.springframework.beans.factory.annotation.Value;
//import org.springframework.stereotype.Service;
//import org.springframework.web.multipart.MultipartFile;
//import software.amazon.awssdk.services.s3.S3Client;
//import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
//import software.amazon.awssdk.services.s3.model.PutObjectRequest;
//
//import java.net.URI;
//import java.net.URL;
//
//@Service
//@RequiredArgsConstructor
//@Slf4j
//public class AwsS3ServiceImpl implements CloudFileStorageService, VideoStorageService {
//    private final S3Client s3Client;
//
//    @Value("${aws.s3.bucket}")
//    private String bucket;
//
//    @Override
//    public URL uploadFile(String keyName, MultipartFile file) {
//        log.info("Inside AwsS3ServiceImpl uploadFile()");
//        try {
//            s3Client.putObject(PutObjectRequest.builder()
//                            .bucket(bucket)
//                            .key(keyName)
//                            .contentType(file.getContentType())
//                            .build(),
//                    software.amazon.awssdk.core.sync.RequestBody.fromInputStream(file.getInputStream(), file.getSize()));
//
//            return s3Client.utilities().getUrl(builder -> builder.bucket(bucket).key(keyName));
//        } catch (Exception e) {
//            throw new RuntimeException("AWS S3 upload failed", e);
//        }
//    }
//
//    @Override
//    public void deleteFileByUrl(String url) {
//        log.info("Inside AwsS3ServiceImpl deleteFileByUrl()");
//        try {
//            String key = new URI(url).getPath().substring(1);
//            s3Client.deleteObject(DeleteObjectRequest.builder().bucket(bucket).key(key).build());
//        } catch (Exception e) {
//            log.warn("Failed to delete from S3: {}", e.getMessage());
//        }
//    }
//
//    @Override
//    public URL uploadVideo(String keyName, MultipartFile file) {
//        log.info("Inside AwsS3ServiceImpl uploadVideo()");
//        return uploadFile(keyName, file);
//    }
//
//    @Override
//    public void deleteVideo(String urlOrKey) {
//        log.info("Inside AwsS3ServiceImpl deleteVideo()");
//        deleteFileByUrl(urlOrKey);
//    }
//}