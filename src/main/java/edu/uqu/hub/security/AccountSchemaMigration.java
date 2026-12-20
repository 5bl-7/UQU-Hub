package edu.uqu.hub.security;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;

/** Adds users.deleted_at to databases created before soft delete existed. Not needed (or valid) on the H2 test schema. */
@Configuration
@Profile("!test")
public class AccountSchemaMigration {
    @Bean
    CommandLineRunner addAccountDeletionMarker(JdbcTemplate db) {
        return args -> {
            Integer columnCount = db.queryForObject(
                    "SELECT COUNT(*) FROM information_schema.columns " +
                    "WHERE table_schema=DATABASE() AND table_name='users' AND column_name='deleted_at'",
                    Integer.class);
            if (columnCount != null && columnCount == 0) {
                db.execute("ALTER TABLE users ADD COLUMN deleted_at TIMESTAMP NULL DEFAULT NULL");
            }
        };
    }
}
