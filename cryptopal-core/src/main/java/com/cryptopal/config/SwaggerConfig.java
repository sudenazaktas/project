package com.cryptopal.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class SwaggerConfig {

    @Bean
    public OpenAPI cryptoPalOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("CryptoPal API")
                        .version("1.0")
                        .description("CryptoPal Crypto Trading Platform API - Manage your crypto portfolio, execute trades, and get AI-powered insights."));
    }
}
