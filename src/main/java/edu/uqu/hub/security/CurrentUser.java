package edu.uqu.hub.security;

import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

@Component
public class CurrentUser {

    private final JdbcTemplate db;

    public CurrentUser(JdbcTemplate db) {
        this.db = db;
    }

    public Map<String, Object> get(Authentication a) {
        return db.queryForMap(
            "SELECT id,full_name,university_email,role,account_status FROM users"
                + " WHERE university_email=? AND deleted_at IS NULL",
            a.getName()
        );
    }

    public long id(Authentication a) {
        return ((Number) get(a).get("id")).longValue();
    }
}
