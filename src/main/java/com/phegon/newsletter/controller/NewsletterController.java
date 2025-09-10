package com.phegon.newsletter.controller;

import com.phegon.newsletter.entity.NewsletterSubscriber;
import com.phegon.newsletter.services.NewsletterService;
import com.phegon.response.Response;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/newsletter")
@RequiredArgsConstructor
public class NewsletterController {

    private final NewsletterService newsletterService;

    @PostMapping("/subscribe")
    public Response<NewsletterSubscriber> subscribe(@RequestParam String email) {
        return newsletterService.subscribe(email);
    }

    @PostMapping("/unsubscribe")
    public Response<String> unsubscribe(@RequestParam String email) {
        return newsletterService.unsubscribe(email);
    }

    @GetMapping("/status")
    public Response<Boolean> getSubscriptionStatus(@RequestParam String email) {
        return newsletterService.getSubscriptionStatus(email);
    }
}