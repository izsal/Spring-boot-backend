package com.example.transactionmanagement.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.crypto.password.Pbkdf2PasswordEncoder;

@Configuration
public class PasswordConfig {

    static boolean isSupportedHash(String hash) {
        // Spring PBKDF2 v5.8 stores 16 salt bytes and 32 derived bytes as hex.
        return hash.matches("[0-9a-fA-F]{96}");
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return Pbkdf2PasswordEncoder.defaultsForSpringSecurity_v5_8();
    }
}
