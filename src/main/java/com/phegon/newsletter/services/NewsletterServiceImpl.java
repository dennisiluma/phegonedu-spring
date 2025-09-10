package com.phegon.newsletter.services;

import com.phegon.newsletter.entity.NewsletterSubscriber;
import com.phegon.newsletter.repositories.NewsletterSubscriberRepository;
import com.phegon.notification.dto.NotificationDTO;
import com.phegon.notification.service.EmailService;
import com.phegon.response.Response;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

@Service
@Slf4j
@RequiredArgsConstructor
public class NewsletterServiceImpl implements NewsletterService {

    private final NewsletterSubscriberRepository newsletterSubscriberRepository;
    private final EmailService emailService;

    @Value("${phegontech.newsletter.confirmation:false}")
    private boolean sendNewsletterConfirmation;

    @Transactional
    @Override
    public Response<NewsletterSubscriber> subscribe(String email) {
        // Check if email already exists
        Optional<NewsletterSubscriber> existingSubscriber = newsletterSubscriberRepository.findByEmail(email);
        
        if (existingSubscriber.isPresent()) {
            NewsletterSubscriber subscriber = existingSubscriber.get();
            if (subscriber.getIsActive()) {
                return Response.<NewsletterSubscriber>builder()
                        .statusCode(HttpStatus.CONFLICT.value())
                        .message("This email is already subscribed to our newsletter.")
                        .data(subscriber)
                        .build();
            } else {
                // Reactivate previously unsubscribed user
                subscriber.setIsActive(true);
                subscriber.setUnsubscribedAt(null);
                NewsletterSubscriber savedSubscriber = newsletterSubscriberRepository.save(subscriber);
                
                sendConfirmationEmail(email);
                
                return Response.<NewsletterSubscriber>builder()
                        .statusCode(HttpStatus.OK.value())
                        .message("Successfully resubscribed to the newsletter!")
                        .data(savedSubscriber)
                        .build();
            }
        }

        // Create new subscriber
        NewsletterSubscriber newSubscriber = new NewsletterSubscriber();
        newSubscriber.setEmail(email);
        NewsletterSubscriber savedSubscriber = newsletterSubscriberRepository.save(newSubscriber);

        sendConfirmationEmail(email);

        return Response.<NewsletterSubscriber>builder()
                .statusCode(HttpStatus.OK.value())
                .message("Successfully subscribed to the newsletter!")
                .data(savedSubscriber)
                .build();
    }

    @Transactional
    @Override
    public Response<String> unsubscribe(String email) {
        Optional<NewsletterSubscriber> subscriberOpt = newsletterSubscriberRepository.findByEmail(email);
        
        if (subscriberOpt.isEmpty()) {
            return Response.<String>builder()
                    .statusCode(HttpStatus.NOT_FOUND.value())
                    .message("Email not found in our newsletter subscriptions.")
                    .build();
        }
        
        NewsletterSubscriber subscriber = subscriberOpt.get();
        if (!subscriber.getIsActive()) {
            return Response.<String>builder()
                    .statusCode(HttpStatus.OK.value())
                    .message("This email was already unsubscribed from our newsletter.")
                    .build();
        }
        
        subscriber.unsubscribe();
        newsletterSubscriberRepository.save(subscriber);

        return Response.<String>builder()
                .statusCode(HttpStatus.OK.value())
                .message("Successfully unsubscribed from the newsletter.")
                .build();
    }

    @Override
    public Response<Boolean> getSubscriptionStatus(String email) {
        Optional<NewsletterSubscriber> subscriberOpt = newsletterSubscriberRepository.findByEmail(email);
        
        if (subscriberOpt.isEmpty()) {
            return Response.<Boolean>builder()
                    .statusCode(HttpStatus.OK.value())
                    .data(false)
                    .message("Email not subscribed.")
                    .build();
        }
        
        return Response.<Boolean>builder()
                .statusCode(HttpStatus.OK.value())
                .data(subscriberOpt.get().getIsActive())
                .message(subscriberOpt.get().getIsActive() ? "Email is subscribed." : "Email is unsubscribed.")
                .build();
    }

    private void sendConfirmationEmail(String email) {
        if (sendNewsletterConfirmation) {
            try {
                Map<String, Object> templateVariables = new HashMap<>();
                templateVariables.put("email", email);

                NotificationDTO confirmationNotification = NotificationDTO.builder()
                        .recipient(email)
                        .subject("Welcome to Our Newsletter!")
                        .templateName("email/newsletter-confirmation")
                        .templateVariables(templateVariables)
                        .build();

                emailService.sendEmail(confirmationNotification);
            } catch (Exception e) {
                log.error("Failed to send newsletter confirmation email to: {}", email, e);
            }
        }
    }
}