package com.smartapply.analyzer.config;

import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestTemplate;

import java.time.Duration;

/**
 * General application configuration.
 *
 * Right now this only defines one bean: a RestTemplate used by
 * {@link com.smartapply.analyzer.service.LlmClientService} to make
 * HTTP calls to the external (free) LLM API for cover letter generation.
 */
@Configuration
public class AppConfig {

    /**
     * RestTemplate = Spring's simple helper class for making HTTP requests
     * (GET/POST/etc.) to other services. We configure sensible timeouts so
     * a slow/unreachable LLM API doesn't hang our whole application.
     */
    @Bean
    public RestTemplate restTemplate(RestTemplateBuilder builder) {
        return builder
                .setConnectTimeout(Duration.ofSeconds(10))
                .setReadTimeout(Duration.ofSeconds(30))
                .build();
    }
}
