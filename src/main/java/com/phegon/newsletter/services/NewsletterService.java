package com.phegon.newsletter.services;

import com.phegon.newsletter.entity.NewsletterSubscriber;
import com.phegon.response.Response;

public interface NewsletterService {
    Response<NewsletterSubscriber> subscribe(String email);
    Response<String> unsubscribe(String email);
    Response<Boolean> getSubscriptionStatus(String email);
}