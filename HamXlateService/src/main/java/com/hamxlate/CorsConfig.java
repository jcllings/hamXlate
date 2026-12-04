package com.hamxlate;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/** Allows the separately hosted UI (React/Angular) to call the API from the browser. */
@Configuration
class CorsConfig implements WebMvcConfigurer {
    private final String[] allowedOrigins;

    CorsConfig(@Value("${hamxlate.cors.allowed-origins:http://localhost:3000,http://localhost:4200}") String[] allowedOrigins) {
        this.allowedOrigins = allowedOrigins;
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")
                .allowedOrigins(allowedOrigins)
                .allowedMethods("GET", "POST")
                .exposedHeaders("Content-Disposition");
    }
}
