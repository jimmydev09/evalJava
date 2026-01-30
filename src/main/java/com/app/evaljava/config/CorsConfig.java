package com.app.evaljava.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.*;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

@Configuration
public class CorsConfig {

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();

        // Orígenes front permitidos
        config.setAllowedOrigins(List.of("http://localhost:5173", "http://127.0.0.1:5173","http://192.168.18.13:5173"));

        // Métodos y cabeceras permitidos
        config.setAllowedMethods(List.of("GET","POST","PUT","PATCH","DELETE","OPTIONS"));
        config.setAllowedHeaders(List.of("*"));

        // Exponer cabeceras
        config.setExposedHeaders(List.of("Authorization","Content-Type","Content-Disposition"));


        config.setAllowCredentials(true);

        // Cache del preflight
        config.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }
}
