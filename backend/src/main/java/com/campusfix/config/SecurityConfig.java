package com.campusfix.config;

import com.campusfix.repository.UserRepository;
import com.campusfix.security.JwtAuthenticationFilter;
import com.campusfix.security.JwtSecret;
import com.campusfix.security.JwtService;
import com.campusfix.security.PasswordHasher;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/** Who may call which endpoint. Stateless: every request carries its own token. */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    /**
     * Provides the hasher used to store and check passwords.
     *
     * @return the password hasher
     */
    @Bean
    public PasswordHasher passwordHasher() {
        return new PasswordHasher();
    }

    /**
     * Provides the service that creates and checks login tokens.
     *
     * @param secret the signing secret from the configuration, never committed to git
     * @param expiryMinutes how long a token stays valid
     * @return the token service
     */
    @Bean
    public JwtService jwtService(@Value("${campusfix.jwt.secret:}") String secret,
                                 @Value("${campusfix.jwt.expiry-minutes}") long expiryMinutes) {
        return new JwtService(JwtSecret.resolve(secret), expiryMinutes);
    }

    /**
     * Sets the access rules. Login, registration, the health check and error pages are
     * open, the admin endpoints need the ADMIN role, and everything else needs a valid
     * token. Sessions are not kept, so each request is checked on its own, and a missing
     * or bad token gets 401.
     *
     * @param http the Spring Security builder
     * @param jwtService used by the filter that reads the token
     * @return the finished filter chain
     * @throws Exception if Spring Security cannot build the chain
     * @param users used by the filter to check that the account exists and is active
     */
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, JwtService jwtService, UserRepository users)
            throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session ->
                        session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/api/auth/**", "/api/health", "/error").permitAll()
                        .requestMatchers("/api/admin/**").hasRole("ADMIN")
                        .anyRequest().authenticated())
                .exceptionHandling(errors -> errors
                        .authenticationEntryPoint(
                                new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))
                .addFilterBefore(new JwtAuthenticationFilter(jwtService, users),
                        UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }
}