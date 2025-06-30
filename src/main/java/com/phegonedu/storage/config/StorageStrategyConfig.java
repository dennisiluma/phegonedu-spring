package com.phegonedu.storage.config;

import com.phegonedu.storage.cloudflare.r2.R2StorageServiceImpl;
import com.phegonedu.storage.cloudflare.streams.CloudflareStreamVideoStorageServiceImpl;
import com.phegonedu.storage.service.CloudFileStorageService;
import com.phegonedu.storage.service.VideoStorageService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;


@Configuration
@RequiredArgsConstructor
public class StorageStrategyConfig {

//    private final AwsS3ServiceImpl awsService;
    private final R2StorageServiceImpl r2Service;
    private final CloudflareStreamVideoStorageServiceImpl cloudflareService;

    @Value("${storage.provider:r2}")
    private String generalProvider;

    @Value("${video.storage.provider:r2}")
    private String videoProvider;



    @Bean
    public CloudFileStorageService cloudFileStorageService() {
        return r2Service;
    }

    @Bean
    public VideoStorageService videoStorageService() {
        return switch (videoProvider.toLowerCase()) {
            case "aws", "r2" -> r2Service;
            case "cloudflare" -> cloudflareService;
            default -> throw new IllegalArgumentException("Invalid video.storage.provider value: " + videoProvider);
        };
    }

//    @Bean
//    public CloudFileStorageService cloudFileStorageService() {
//        return generalProvider.equalsIgnoreCase("aws") ? awsService : r2Service;
//    }
//
//    @Bean
//    public VideoStorageService videoStorageService() {
//        return switch (videoProvider.toLowerCase()) {
//            case "aws" -> awsService;
//            case "r2" -> r2Service;
//            case "cloudflare" -> cloudflareService;
//            default -> throw new IllegalArgumentException("Invalid video.storage.provider value: " + videoProvider);
//        };
//    }
}
