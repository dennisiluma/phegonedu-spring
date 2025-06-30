package com.phegonedu.storage.cloudflare.streams;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.phegonedu.storage.dto.VideoUploadResult;
import com.phegonedu.storage.service.VideoStorageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.MalformedURLException;
import java.net.URI;
import java.net.URL;
import java.time.Duration;


//@Service
//@RequiredArgsConstructor
//@Slf4j
//public class CloudflareStreamVideoStorageServiceImpl implements VideoStorageService {
//
//    @Value("${cloudflare.stream.account-id}")
//    private String accountId;
//
//    @Value("${cloudflare.stream.api-token}")
//    private String apiToken;
//
//    @Value("${cloudflare.stream.upload-url}")
//    private String uploadUrl;
//
//    @Value("${cloudflare.stream.playback-url-prefix}")
//    private String playbackUrlPrefix; // e.g. https://customer-abc123.cloudflarestream.com
//
//    @Value("${cloudflare.stream.endpoint}")
//    private String streamApiBase; // e.g. https://api.cloudflare.com/client/v4/accounts/${account-id}/stream
//
//    private final RestTemplate restTemplate;
//    private final ObjectMapper objectMapper;
//
//    @Override
//    public VideoUploadResult uploadVideo(String keyName, MultipartFile file) {
//        log.info("Uploading video to Cloudflare Stream: {}", keyName);
//        try {
//            ByteArrayResource resource = new ByteArrayResource(file.getBytes()) {
//                @Override
//                public String getFilename() {
//                    return keyName;
//                }
//            };
//
//            MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
//            body.add("file", resource);
//            body.add("requireSignedURLs", "false");
//            body.add("meta[name]", keyName);
//
//            HttpHeaders headers = new HttpHeaders();
//            headers.setContentType(MediaType.MULTIPART_FORM_DATA);
//            headers.setBearerAuth(apiToken);
//
//            HttpEntity<MultiValueMap<String, Object>> request = new HttpEntity<>(body, headers);
//
//            ResponseEntity<String> response = restTemplate.exchange(uploadUrl, HttpMethod.POST, request, String.class);
//
//            if (response.getStatusCode() == HttpStatus.OK) {
//                JsonNode json = objectMapper.readTree(response.getBody());
//
//                String uid = json.path("result").path("uid").asText();
//
//                if (uid == null || uid.isEmpty()) {
//                    throw new RuntimeException("Could not extract video UID from Cloudflare response");
//                }
//
//                // Construct playback URL
//                String videoUrl = playbackUrlPrefix + "/" + uid;
//                log.info("Cloudflare Stream video uploaded: {}", videoUrl);
//
//                return VideoUploadResult.builder()
//                        .playbackUrl(URI.create(videoUrl).toURL())
//                        .cloudflareVideoId(uid)
//                        .build();
//            } else {
//                throw new RuntimeException("Cloudflare Stream upload failed: " + response.getStatusCode());
//            }
//        } catch (IOException e) {
//            throw new RuntimeException("Cloudflare Stream upload failed", e);
//        }
//    }
//
//    @Override
//    public void deleteVideo(String urlOrKey) {
//        log.info("Deleting video from Cloudflare Stream: {}", urlOrKey);
//        try {
//            String uid;
//
//            // Extract UID from full playback URL or accept raw key
//            if (urlOrKey.startsWith("http")) {
//                uid = urlOrKey.substring(urlOrKey.lastIndexOf('/') + 1);
//            } else {
//                uid = urlOrKey;
//            }
//
//            String deleteUrl = streamApiBase + "/" + uid;
//
//            HttpHeaders headers = new HttpHeaders();
//            headers.setBearerAuth(apiToken);
//
//            HttpEntity<Void> request = new HttpEntity<>(headers);
//            restTemplate.exchange(deleteUrl, HttpMethod.DELETE, request, Void.class);
//
//            log.info("Deleted Cloudflare Stream video with UID: {}", uid);
//
//        } catch (Exception e) {
//            log.error("Failed to delete Cloudflare Stream video: {}", e.getMessage());
//        }
//    }
//}


@Service
@RequiredArgsConstructor
@Slf4j
public class CloudflareStreamVideoStorageServiceImpl implements VideoStorageService {

    @Value("${cloudflare.stream.account-id}")
    private String accountId;

    @Value("${cloudflare.stream.api-token}")
    private String apiToken;

    @Value("${cloudflare.stream.upload-url}")
    private String uploadUrl; // This is typically https://api.cloudflare.com/client/v4/accounts/${accountId}/stream

    @Value("${cloudflare.stream.playback-url-prefix}")
    private String playbackUrlPrefix; // e.g. https://customer-abc123.cloudflarestream.com

    @Value("${cloudflare.stream.endpoint}") // This might be redundant if uploadUrl is already base + /stream
    private String streamApiBase; // e.g. https://api.cloudflare.com/client/v4/accounts/${account-id}/stream

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;


    @Override
    public VideoUploadResult uploadVideo(String keyName, MultipartFile file) { // <--- Changed return type
        log.info("Uploading video to Cloudflare Stream: {}", keyName);
        try {
            ByteArrayResource resource = new ByteArrayResource(file.getBytes()) {
                @Override
                public String getFilename() {
                    return file.getOriginalFilename(); // Use original filename for better metadata
                }
            };

            MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
            body.add("file", resource);
            // Consider setting this to "true" for your tutorial videos if you implement secure playback
            body.add("requireSignedURLs", "false"); // Set to true for secure videos
            body.add("meta[name]", keyName);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.MULTIPART_FORM_DATA);
            headers.setBearerAuth(apiToken);

            HttpEntity<MultiValueMap<String, Object>> request = new HttpEntity<>(body, headers);

            ResponseEntity<String> response = restTemplate.exchange(uploadUrl, HttpMethod.POST, request, String.class);

            if (response.getStatusCode() == HttpStatus.OK) {
                JsonNode json = objectMapper.readTree(response.getBody());

                String uid = json.path("result").path("uid").asText();
                if (uid == null || uid.isEmpty()) {
                    throw new RuntimeException("Could not extract video UID from Cloudflare response");
                }

                long durationInSeconds = json.path("result").path("duration").asLong(); // <--- Get duration

                String videoPlaybackBaseUrl = playbackUrlPrefix + "/" + uid;

//                URL playbackUrl = new URL(videoPlaybackBaseUrl + "/iframe"); // Or just the base if you prefer the non-iframe URL

                log.info("Cloudflare Stream video uploaded. UID: {}, Playback URL: {}", uid, videoPlaybackBaseUrl + "/iframe");

                return VideoUploadResult.builder() // <--- Return the DTO
                        .cloudflareVideoId(uid)
                        .playbackUrl(URI.create(videoPlaybackBaseUrl + "/iframe").toURL())
                        .duration(Duration.ofSeconds(durationInSeconds))
                        .build();

            } else {
                throw new RuntimeException("Cloudflare Stream upload failed: " + response.getStatusCode() + " - " + response.getBody());
            }
        } catch (IOException e) {
            throw new RuntimeException("Cloudflare Stream upload failed", e);
        }
    }


    // deleteVideo method remains the same
    @Override
    public void deleteVideo(String urlOrKey) {
        log.info("Deleting video from Cloudflare Stream: {}", urlOrKey);
        try {
            String uid;

            // Extract UID from full playback URL or accept raw key
            if (urlOrKey.startsWith("http")) {
                // Adjust extraction if playbackUrlPrefix includes /iframe or similar
                // A more robust way might be to parse the URL and get the last path segment
                String path = new URL(urlOrKey).getPath();
                uid = path.substring(path.lastIndexOf('/') + 1);
                if (uid.equals("iframe")) { // Handle cases like /UID/iframe
                    uid = path.substring(path.lastIndexOf('/', path.length() - 2) + 1, path.lastIndexOf('/'));
                }
            } else {
                uid = urlOrKey;
            }

            String deleteUrl = streamApiBase + "/" + uid; // Ensure streamApiBase is correct for DELETE endpoint

            HttpHeaders headers = new HttpHeaders();
            headers.setBearerAuth(apiToken);

            HttpEntity<Void> request = new HttpEntity<>(headers);
            restTemplate.exchange(deleteUrl, HttpMethod.DELETE, request, Void.class);

            log.info("Deleted Cloudflare Stream video with UID: {}", uid);

        } catch (Exception e) {
            log.error("Failed to delete Cloudflare Stream video: {}", e.getMessage());
        }
    }



    private String extractVideoUid(String urlOrKey) throws MalformedURLException {
        if (urlOrKey.startsWith("http")) {
            String path = new URL(urlOrKey).getPath();
            String uid = path.substring(path.lastIndexOf('/') + 1);
            if (uid.equals("iframe")) {
                uid = path.substring(path.lastIndexOf('/', path.length() - 2) + 1, path.lastIndexOf('/'));
            }
            return uid;
        }
        return urlOrKey;
    }


}
