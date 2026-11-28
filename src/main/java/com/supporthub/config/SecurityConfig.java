
package com.supporthub.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http)
            throws Exception {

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

            .logout(logout -> logout
                .logoutUrl("/logout")
                .logoutSuccessUrl("/login?logout")
                .permitAll()
            );

        return http.build();
    }
}
