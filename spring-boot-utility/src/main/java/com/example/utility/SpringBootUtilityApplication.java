package com.example.utility;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Spring Boot Utility - Examples for sending large datasets from API endpoints.
 * 
 * This project demonstrates multiple approaches:
 * 1. Simple List Response - Return all data at once
 * 2. Pagination - Return data in pages
 * 3. Streaming Response - Stream data as it's generated
 * 4. Chunked Response - Send data in chunks
 * 5. Reactive Flux - Reactive streaming with backpressure
 */
@SpringBootApplication
public class SpringBootUtilityApplication {

    public static void main(String[] args) {
        SpringApplication.run(SpringBootUtilityApplication.class, args);
    }
}
