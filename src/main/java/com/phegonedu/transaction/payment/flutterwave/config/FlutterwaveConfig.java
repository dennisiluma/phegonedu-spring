package com.phegonedu.transaction.payment.flutterwave.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;


@Data
@Configuration
@ConfigurationProperties(prefix = "flutterwave")
public class FlutterwaveConfig {
    private String publicKey;
    private String secretKey;
    private String encryptionKey;
    private String webhookSecretHash;
    private String redirectUrl;
    private String paymentUrl = "https://api.flutterwave.com/v3/payments";
}