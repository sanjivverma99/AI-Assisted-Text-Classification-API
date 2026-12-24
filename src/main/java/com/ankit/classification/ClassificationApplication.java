package com.ankit.classification;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Entry point of the application.
 * Spring Boot starts an embedded Tomcat server and wires up
 * the controllers and services in this package automatically.
 */
@SpringBootApplication
public class ClassificationApplication {

    public static void main(String[] args) {
        SpringApplication.run(ClassificationApplication.class, args);
    }
}
