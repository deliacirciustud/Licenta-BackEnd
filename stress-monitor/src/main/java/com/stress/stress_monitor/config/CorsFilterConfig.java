package com.stress.stress_monitor.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.filter.CorsFilter;

import java.util.Arrays;

@Configuration
public class CorsFilterConfig {

    @Bean
    public CorsFilter corsFilter() {
        CorsConfiguration config = new CorsConfiguration();
        // Allow the Angular dev server origin
        config.setAllowedOrigins(Arrays.asList("http://localhost:4200"));
        // Allow all standard HTTP methods (including OPTIONS for preflight)
        config.setAllowedMethods(Arrays.asList("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        // Allow all headers (you may restrict this to specific headers if needed)
        config.setAllowedHeaders(Arrays.asList("*"));
        // Allow credentials (cookies, authorization headers) – required if you use them
        config.setAllowCredentials(true);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        // Apply this CORS policy to all /api/** endpoints
        source.registerCorsConfiguration("/api/**", config);

        return new CorsFilter(source);
    }
}