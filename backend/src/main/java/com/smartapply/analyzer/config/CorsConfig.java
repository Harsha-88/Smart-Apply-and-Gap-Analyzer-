package com.smartapply.analyzer.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Allows our frontend (a plain HTML/CSS/JS app, usually opened via a local
 * static server on a different port, e.g. http://127.0.0.1:5500) to call
 * this backend's REST APIs from the browser.
 *
 * Without this, the browser blocks the requests with a CORS error, because
 * frontend and backend are technically running on different "origins"
 * (different ports count as different origins).
 *
 * NOTE: allowedOrigins("*") is fine for local learning/development. If you
 * ever deploy this publicly, replace "*" with your actual frontend's domain.
 */
@Configuration
public class CorsConfig implements WebMvcConfigurer {

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")
                .allowedOrigins("*")
                .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
                .allowedHeaders("*");
    }
}
