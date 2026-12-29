package com.solenia.order_service.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.filter.OncePerRequestFilter;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.util.Base64;
import java.util.List;

@Configuration
public class SecurityConfig {

    @Bean
    SecurityFilterChain devSecurityFilterChain(
            HttpSecurity http,
            JsonMapper mapper
    ) throws Exception {

        var filter = new OncePerRequestFilter() {
            @Override
            protected void doFilterInternal(
                    HttpServletRequest request,
                    HttpServletResponse response,
                    FilterChain chain
            ) throws ServletException, IOException {

                String authorization = request.getHeader("Authorization");

                if (authorization == null
                        || !authorization.startsWith("Bearer ")) {
                    response.sendError(401, "Enviar Bearer token");
                    return;
                }

                Long userId;

                try {
                    String token = authorization.substring(7).trim();
                    String[] parts = token.split("\\.");

                    byte[] payload = Base64.getUrlDecoder()
                            .decode(parts[1]);

                    String subject = mapper.readTree(payload)
                            .path("sub")
                            .asText();

                    userId = Long.valueOf(subject);
                } catch (RuntimeException ex) {
                    response.sendError(400, "No se pudo leer sub del token");
                    return;
                }

                var authentication =
                        UsernamePasswordAuthenticationToken.authenticated(
                                userId,
                                null,
                                List.of()
                        );

                var context = SecurityContextHolder.createEmptyContext();
                context.setAuthentication(authentication);
                SecurityContextHolder.setContext(context);

                chain.doFilter(request, response);
            }
        };

        return http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.STATELESS)
                )
                .authorizeHttpRequests(auth -> auth
                        .anyRequest().authenticated()
                )
                .addFilterBefore(
                        filter,
                        UsernamePasswordAuthenticationFilter.class
                )
                .build();
    }
}