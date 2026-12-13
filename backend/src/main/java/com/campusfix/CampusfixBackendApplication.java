package com.campusfix;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Starts the CampusFix backend: a Spring Boot application with the REST API. */
@SpringBootApplication
public class CampusfixBackendApplication {

    /**
     * @param args command-line arguments, passed on to Spring
     */
    public static void main(String[] args) {
        SpringApplication.run(CampusfixBackendApplication.class, args);
    }
}