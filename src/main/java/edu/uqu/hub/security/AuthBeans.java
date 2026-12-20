package edu.uqu.hub.security;

import org.springframework.context.annotation.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.*;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class AuthBeans {

    @Bean
    UserDetailsService userDetailsService(JdbcTemplate db) {
        return email -> {
            var rows = db.query(
                "SELECT university_email,password_hash,role,account_status,deleted_at FROM users"
                    + " WHERE university_email=? AND deleted_at IS NULL",
                (rs, n) -> new Object[] {
                    rs.getString(1),
                    rs.getString(2),
                    rs.getString(3),
                    rs.getString(4),
                    rs.getTimestamp(5)
                },
                email
            );
            if (rows.isEmpty()) throw new UsernameNotFoundException("User not found");
            Object[] x = rows.get(0);
            return User.withUsername((String) x[0])
                .password((String) x[1])
                .roles((String) x[2])
                .disabled("SUSPENDED".equals(x[3]) || "PENDING".equals(x[3]) || x[4] != null)
                .build();
        };
    }

    @Bean
    AuthenticationManager authenticationManager(
        org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration c
    ) throws Exception {
        return c.getAuthenticationManager();
    }
}
