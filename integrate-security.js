const fs = require("fs");
const path = require("path");

const root = process.cwd();
const configDir = path.join(
    root,
    "src/main/java/com/axelor/ragassistant/config"
);

const pom = path.join(root, "pom.xml");

if (!fs.existsSync(pom) || !fs.existsSync(configDir)) {
    console.error("ERROR: Run this script from the project root.");
    process.exit(1);
}

const target = path.join(configDir, "ApiSecurityConfiguration.java");

const source = `package com.axelor.ragassistant.config;

import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

@Configuration
public class ApiSecurityConfiguration {

    @Value("\${app.cors.allowed-origin:http://localhost:5173}")
    private String allowedOrigin;

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();

        configuration.setAllowedOrigins(List.of(allowedOrigin));
        configuration.setAllowedMethods(
                List.of("GET", "POST", "PUT", "DELETE", "OPTIONS")
        );
        configuration.setAllowedHeaders(List.of("*"));
        configuration.setAllowCredentials(false);
        configuration.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source =
                new UrlBasedCorsConfigurationSource();

        source.registerCorsConfiguration("/api/**", configuration);
        return source;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http)
            throws Exception {

        http
            .cors(Customizer.withDefaults())
            .csrf(csrf -> csrf.ignoringRequestMatchers("/api/**"))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/api/**").permitAll()
                .anyRequest().authenticated()
            );

        return http.build();
    }
}
`;

if (fs.existsSync(target)) {
    const backup = target + ".auto-backup";
    if (!fs.existsSync(backup)) {
        fs.copyFileSync(target, backup);
        console.log("Existing security configuration backed up.");
    }
}

fs.writeFileSync(target, source, "utf8");

console.log("API CORS configuration created.");
console.log("Development API security configuration created.");
console.log("Allowed frontend origin: http://localhost:5173");
console.log("Existing application properties were not changed.");