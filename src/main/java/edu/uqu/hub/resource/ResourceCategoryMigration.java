package edu.uqu.hub.resource;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * Adds resources.category to databases created before resource types existed. Files uploaded earlier become
 * OTHER. Not needed (or valid) on the H2 test schema, which already has the column.
 */
@Configuration
@Profile("!test")
public class ResourceCategoryMigration {
    @Bean
    CommandLineRunner addResourceCategory(JdbcTemplate db) {
        return args -> {
            Integer columnCount = db.queryForObject(
                    "SELECT COUNT(*) FROM information_schema.columns "
                            + "WHERE table_schema=DATABASE() AND table_name='resources' AND column_name='category'",
                    Integer.class);
            if (columnCount != null && columnCount == 0) {
                db.execute("ALTER TABLE resources ADD COLUMN category VARCHAR(20) NOT NULL DEFAULT 'OTHER' AFTER description");
                db.execute("ALTER TABLE resources ADD CONSTRAINT chk_resource_category "
                        + "CHECK (category IN ('LECTURE', 'LAB', 'SUMMARY', 'PRACTICE', 'OTHER'))");
            }
        };
    }
}
