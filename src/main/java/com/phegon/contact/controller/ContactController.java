package com.phegon.contact.controller;

import com.phegon.contact.entity.ContactRequest;
import com.phegon.contact.service.ContactService;
import com.phegon.response.Response;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/contact")
@RequiredArgsConstructor
public class ContactController {

    private final ContactService contactService;

    @PostMapping
    public ResponseEntity<Response<ContactRequest>> submitContactForm(@RequestBody ContactRequest contactRequest) {
       return ResponseEntity.ok(contactService.contactUs(contactRequest));
    }
}