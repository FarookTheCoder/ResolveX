
package com.supporthub.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.core.session.SessionRegistryImpl;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.session.HttpSessionEventPublisher;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    // Tracks authenticated user sessions.
    @Bean
    public SessionRegistry sessionRegistry() {
        return new SessionRegistryImpl();
    }

    // Keeps the session registry updated when sessions are destroyed.
    @Bean
    public HttpSessionEventPublisher httpSessionEventPublisher() {
        return new HttpSessionEventPublisher();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            SessionRegistry sessionRegistry) throws Exception {

        http
            .authorizeHttpRequests(auth -> auth

                .requestMatchers(
                    "/", "/login",
                    "/invite/**",

                    // Password reset and OTP pages
                    "/forgot-password",
                    "/send-otp",
                    "/verify-otp",
                    "/reset-password",

                    // Static resources
                    "/css/**", "/js/**", "/images/**",
                    "/error"
                ).permitAll()

                // ADMIN and SUPER_ADMIN access
                .requestMatchers("/admin/**")
                .hasAnyRole("ADMIN", "SUPER_ADMIN")

                // SUPPORT_AGENT access
                .requestMatchers("/agent/**")
                .hasRole("SUPPORT_AGENT")

                // EMPLOYEE access
                .requestMatchers("/employee/**")
                .hasRole("EMPLOYEE")

                // AI chatbot access only for EMPLOYEE
                .requestMatchers("/api/ai/**")
                .hasRole("EMPLOYEE")

                .anyRequest().authenticated()
            )

            .formLogin(form -> form
                .loginPage("/login")
                .loginProcessingUrl("/login")
                .usernameParameter("email")
                .passwordParameter("password")
                .defaultSuccessUrl("/dashboard", true)
                .failureUrl("/login?error")
                .permitAll()
            )

            // Register authenticated sessions with Spring Security.
            .sessionManagement(session -> session
                .maximumSessions(-1)
                .sessionRegistry(sessionRegistry)
            )

            .logout(logout -> logout
                .logoutUrl("/logout")
                .logoutSuccessUrl("/login?logout")
                .permitAll()
            );

        return http.build();
    }
}
