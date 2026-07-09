package com.findme.config;

import com.findme.security.JwtAuthenticationFilter;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * Spring Security configuration with JWT-based stateless authentication.
 * CSRF disabled (stateless), CORS configured, method-level security enabled.
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .headers(headers -> headers.frameOptions(f -> f.sameOrigin()))
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session ->
                        session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint((request, response, authException) -> {
                            System.err.println("[DEBUG SecurityConfig] Unauthorized access to: " + request.getRequestURI() + " - Error: " + authException.getMessage());
                            response.sendError(jakarta.servlet.http.HttpServletResponse.SC_UNAUTHORIZED, "Unauthorized");
                        })
                )
                .authorizeHttpRequests(auth -> auth
                        // Public endpoints
                        .requestMatchers("/v1/auth/**").permitAll()
                        .requestMatchers("/v1/tracking/**").permitAll()
                        .requestMatchers("/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll()
                        .requestMatchers("/actuator/health").permitAll()
                        .requestMatchers("/h2-console/**").permitAll()
                        .requestMatchers(org.springframework.http.HttpMethod.OPTIONS, "/**").permitAll()

                        // Admin only
                        .requestMatchers("/v1/admin/**").hasAnyRole("SUPER_ADMIN", "COMPANY_ADMIN")
                        .requestMatchers("/v1/companies/**").hasRole("SUPER_ADMIN")

                        // Branch management
                        .requestMatchers(HttpMethod.POST, "/v1/branches/**")
                            .hasAnyRole("SUPER_ADMIN", "COMPANY_ADMIN")
                        .requestMatchers(HttpMethod.PUT, "/v1/branches/**")
                            .hasAnyRole("SUPER_ADMIN", "COMPANY_ADMIN", "HUB_MANAGER")
                        .requestMatchers(HttpMethod.DELETE, "/v1/branches/**")
                            .hasAnyRole("SUPER_ADMIN", "COMPANY_ADMIN")

                        // Settlement and accounting — restricted
                        .requestMatchers("/v1/settlements/approve/**")
                            .hasAnyRole("SUPER_ADMIN", "COMPANY_ADMIN", "ACCOUNTANT")
                        .requestMatchers("/v1/accounting/**")
                            .hasAnyRole("SUPER_ADMIN", "COMPANY_ADMIN", "ACCOUNTANT")

                        // Audit logs — read only for admins
                        .requestMatchers("/v1/audit-logs/**")
                            .hasAnyRole("SUPER_ADMIN", "COMPANY_ADMIN", "ACCOUNTANT")

                        // All other endpoints require authentication
                        .anyRequest().authenticated()
                )
                .addFilterBefore(jwtAuthenticationFilter,
                        UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }

    @Bean
    public AuthenticationManager authenticationManager(
            AuthenticationConfiguration authConfig) throws Exception {
        return authConfig.getAuthenticationManager();
    }
}
