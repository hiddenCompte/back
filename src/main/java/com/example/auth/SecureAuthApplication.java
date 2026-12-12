package com.example.auth;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@SpringBootApplication(scanBasePackages = {"com.example.auth", "com.example.shop"})
@EntityScan(basePackages = {"com.example.auth", "com.example.shop"})
@EnableJpaRepositories(basePackages = {"com.example.auth", "com.example.shop"})
public class SecureAuthApplication {
    public static void main(String[] args) {
        SpringApplication.run(SecureAuthApplication.class, args);
    }
}
