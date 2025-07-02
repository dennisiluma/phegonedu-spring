package com.phegonedu.contact.controller;

import com.phegonedu.contact.entity.ContactRequest;
import com.phegonedu.contact.service.ContactService;
import com.phegonedu.response.Response;
import com.zaxxer.hikari.HikariDataSource;
import com.zaxxer.hikari.HikariPoolMXBean;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.sql.DataSource;
import java.util.HashMap;
import java.util.Map;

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