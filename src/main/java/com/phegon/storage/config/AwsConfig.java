//package com.phegonedu.storage.config;
//
//import org.springframework.beans.factory.annotation.Value;
//import org.springframework.context.annotation.Bean;
//import org.springframework.context.annotation.Configuration;
//import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
//import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
//import software.amazon.awssdk.regions.Region;
//import software.amazon.awssdk.services.s3.S3Client;
//
//
//@Configuration
//public class AwsConfig {
//
//    @Value("${aws.access-key-id}")
//    private String accessKeyId;
//
//    @Value("${aws.secret-access-key}")
//    private String secretKey;
//
//    @Value("${aws.s3.region}")
//    private String awsRegion;
//
//
//    @Bean
//    public StaticCredentialsProvider staticCredentialsProvider() {
//        return StaticCredentialsProvider.create(
//                AwsBasicCredentials.create(accessKeyId, secretKey)
//        );
//    }
//
//    @Bean
//    public S3Client s3Client(StaticCredentialsProvider credentialsProvider) {
//        return S3Client.builder()
//                .region(Region.of(awsRegion))
//                .credentialsProvider(credentialsProvider)
//                .build();
//    }
//}
