package com.driveeasy.crfms;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class DriveEasyCrfmsApplication {

    public static void main(String[] args) {
        SpringApplication.run(DriveEasyCrfmsApplication.class, args);
    }
}
