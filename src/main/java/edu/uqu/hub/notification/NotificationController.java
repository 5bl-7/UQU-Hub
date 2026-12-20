package edu.uqu.hub.notification;

import edu.uqu.hub.security.CurrentUser;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final JdbcTemplate db;
    private final CurrentUser me;

    public NotificationController(JdbcTemplate db, CurrentUser me) {
        this.db = db;
        this.me = me;
    }

    @GetMapping
    public List<Map<String, Object>> list(Authentication a) {
        return db.queryForList(
            "SELECT id,message,related_booking_id,created_at,read_at FROM notifications"
                + " WHERE recipient_id=? ORDER BY created_at DESC LIMIT 50",
            me.id(a)
        );
    }

    @PatchMapping("/{id}/read")
    public Map<String, Object> read(@PathVariable long id, Authentication a) {
        int n = db.update("UPDATE notifications SET read_at=NOW() WHERE id=? AND recipient_id=?", id, me.id(a));
        if (n == 0) throw new IllegalArgumentException("Notification not found");
        return Map.of("message", "Notification marked as read");
    }
}
