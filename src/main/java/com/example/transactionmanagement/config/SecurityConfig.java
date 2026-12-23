package com.example.transactionmanagement.config;

import com.example.transactionmanagement.repository.UserRepository;
import com.example.transactionmanagement.security.AccountDetails;
import com.example.transactionmanagement.security.BearerTokenFilter;
import com.example.transactionmanagement.security.RequestLoggingFilter;
import com.example.transactionmanagement.service.AuthService;
import jakarta.servlet.DispatcherType;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;

@Configuration
@RequiredArgsConstructor
public class SecurityConfig {

    private final ObjectMapper mapper;

    @Bean
    AuthenticationManager authenticationManager(UserRepository users, PasswordEncoder encoder) {
        var provider = new DaoAuthenticationProvider(username -> users.findByUsername(username)
                // V1 did not enforce a password format. Reject unsupported legacy credentials.
                .filter(user -> PasswordConfig.isSupportedHash(user.getPasswordHash()))
                .map(AccountDetails::new)
                .orElseThrow(() -> new UsernameNotFoundException("User tidak ditemukan")));
        provider.setPasswordEncoder(encoder);
        return new ProviderManager(provider);
    }

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, AuthService authService) throws Exception {
        return http
                // Credentials are sent explicitly in Authorization, never in a cookie.
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .logout(logout -> logout.disable())
                .authorizeHttpRequests(auth -> auth
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/auth/register", "/api/auth/login").permitAll()
                        .requestMatchers(
                                "/docs",
                                "/swagger-ui/**",
                                "/openapi.json",
                                "/openapi.json/**"
                        ).permitAll()
                        .requestMatchers("/api/users").hasRole("ADMIN")
                        .anyRequest().authenticated())
                .exceptionHandling(errors -> errors
                        .authenticationEntryPoint((request, response, exception) -> {
                            response.setHeader(HttpHeaders.WWW_AUTHENTICATE, "Bearer");
                            problem(response, 401, "Token tidak ada, tidak valid, atau kedaluwarsa");
                        })
                        .accessDeniedHandler((request, response, exception) ->
                                problem(response, 403, "Akses ditolak")))
                .addFilterBefore(new BearerTokenFilter(authService), UsernamePasswordAuthenticationFilter.class)
                .addFilterBefore(new RequestLoggingFilter(), BearerTokenFilter.class)
                .build();
    }

    private void problem(HttpServletResponse response, int status, String detail) throws IOException {
        response.setStatus(status);
        response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        var problem = ProblemDetail.forStatus(status);
        problem.setDetail(detail);
        mapper.writeValue(response.getOutputStream(), problem);
    }
}
