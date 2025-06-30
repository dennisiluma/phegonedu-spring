package com.phegonedu.storage.dto;// package com.phegonedu.resource.dtos; (or wherever you keep DTOs)
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Builder;
import lombok.Data;

import java.net.URL;
import java.time.Duration;

@Data
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class VideoUploadResult {
    private String cloudflareVideoId; // This is the UID
    private URL playbackUrl;         // The full playback URL (e.g., https://customer-xxx.cloudflarestream.com/UID)
    private Duration duration;
}