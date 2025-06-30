package com.phegonedu;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@EnableAsync
public class PhegoneduApplication {

    public static void main(String[] args) {

        SpringApplication.run(PhegoneduApplication.class, args);
    }

}


