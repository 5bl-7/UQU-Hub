package edu.uqu.hub.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class AdminBootstrap {

    @Bean
    CommandLineRunner createAdmin(
        JdbcTemplate db,
        PasswordEncoder encoder,
        @Value("${ADMIN_EMAIL:}") String email,
        @Value("${ADMIN_PASSWORD:}") String password
    ) {
        return args -> {
            if (email.isBlank() || password.length() < 12) return;
            String adminEmail = email.trim().toLowerCase(java.util.Locale.ROOT);
            Integer n = db.queryForObject(
                "SELECT COUNT(*) FROM users WHERE university_email=?",
                Integer.class,
                adminEmail
            );
            if (n != null && n == 0) db.update(
                "INSERT INTO users(full_name,university_email,password_hash,role,account_status) VALUES(?,?,?,?,?)",
                "UQU Hub Admin",
                adminEmail,
                encoder.encode(password),
                "ADMIN",
                "ACTIVE"
            );
        };
    }
}
