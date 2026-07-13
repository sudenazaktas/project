package com.cryptopal;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class CryptoPalApplication {

    public static void main(String[] args) {
        SpringApplication.run(CryptoPalApplication.class, args);
    }
}
