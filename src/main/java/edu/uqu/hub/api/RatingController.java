package edu.uqu.hub.api;

import edu.uqu.hub.notification.NotificationService;
import edu.uqu.hub.security.CurrentUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/ratings")
public class RatingController {

    private final JdbcTemplate db;
    private final CurrentUser me;
    private final NotificationService notifications;

    public RatingController(JdbcTemplate db, CurrentUser me, NotificationService notifications) {
        this.db = db;
        this.me = me;
        this.notifications = notifications;
    }

    public record Review(@Positive long bookingId, @Min(1) @Max(5) int score, @Size(max = 1000) String comment) {}

    @PostMapping
    @PreAuthorize("hasRole('STUDENT')")
    public Map<String, Object> rate(@Valid @RequestBody Review r, Authentication a) {
        long student = me.id(a);
        Integer count = db.queryForObject(
            "SELECT COUNT(*) FROM bookings WHERE id=? AND student_id=? AND booking_status='COMPLETED'",
            Integer.class,
            r.bookingId(),
            student
        );
        if (count == null || count == 0)
            throw new IllegalArgumentException("Only your completed sessions can be rated");
        Integer already = db.queryForObject("SELECT COUNT(*) FROM ratings WHERE booking_id=?", Integer.class, r.bookingId());
        if (already != null && already > 0)
            throw new ConflictException("You have already rated this session");
        Long mentor = db.queryForObject("SELECT mentor_id FROM bookings WHERE id=?", Long.class, r.bookingId());
        db.update(
            "INSERT INTO ratings(booking_id,student_id,mentor_id,score,comment) VALUES(?,?,?,?,?)",
            r.bookingId(),
            student,
            mentor,
            r.score(),
            r.comment()
        );
        // the mentor is told; the score and comment show on the session and in the mentor's public reviews
        notifications.send(mentor, "A student rated your session", r.bookingId());
        return Map.of("message", "Thank you for your feedback");
    }
}
