package edu.uqu.hub.booking;

import edu.uqu.hub.notification.NotificationService;
import edu.uqu.hub.security.CurrentUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.net.URISyntaxException;
import java.sql.PreparedStatement;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Booking life-cycle: PENDING -> ACCEPTED -> COMPLETED, or PENDING -> REJECTED, or PENDING/ACCEPTED -> CANCELLED.
 * Every state change runs in a transaction, and the slot row is locked (SELECT ... FOR UPDATE) when a booking is
 * created so two students cannot reserve the same slot at the same time. Accepting a request records where the
 * session happens: in person (a place) or online (a Discord, Microsoft Teams or Zoom link), with an optional note.
 */
@RestController
@RequestMapping("/api/bookings")
public class BookingController {
    private static final String LIST_SQL =
            "SELECT b.*, s.starts_at, s.ends_at, c.course_code, c.name course_name, c.name_ar course_name_ar, "
                    + "st.full_name student_name, m.full_name mentor_name, r.score rating_score, r.comment rating_comment "
                    + "FROM bookings b JOIN availability_slots s ON s.id=b.slot_id JOIN courses c ON c.id=b.course_id "
                    + "JOIN users st ON st.id=b.student_id JOIN users m ON m.id=b.mentor_id "
                    + "LEFT JOIN ratings r ON r.booking_id=b.id WHERE ";

    private final JdbcTemplate db;
    private final CurrentUser me;
    private final NotificationService notifications;

    public BookingController(JdbcTemplate db, CurrentUser me, NotificationService notifications) {
        this.db = db;
        this.me = me;
        this.notifications = notifications;
    }

    public record Request(@Positive long mentorId, @Positive long courseId, @Positive long slotId,
                          @Size(max = 1000) String topicNote) {}

    /** ACCEPTED needs the meeting details; REJECTED may carry a short note for the student. */
    public record Decision(@NotBlank String decision, String meetingMode, @Size(max = 150) String meetingPlace,
                           @Size(max = 1000) String meetingLink, @Size(max = 500) String mentorNote) {}

    public record Meeting(@NotBlank String meetingMode, @Size(max = 150) String meetingPlace,
                          @Size(max = 1000) String meetingLink, @Size(max = 500) String mentorNote) {}

    /** Online sessions may only link to these services (and their sub-domains, e.g. us02web.zoom.us). */
    private static final List<String> MEETING_HOSTS =
            List.of("discord.gg", "discord.com", "teams.microsoft.com", "teams.live.com", "zoom.us");

    /**
     * Checks the meeting details a mentor gives and returns them cleaned up as {mode, place, link, note}.
     * IN_PERSON needs a place; ONLINE needs an https link to Discord, Microsoft Teams or Zoom.
     */
    public static String[] checkMeeting(String mode, String place, String link, String note) {
        String m = mode == null ? "" : mode.trim().toUpperCase(Locale.ROOT);
        String p = place == null ? "" : place.trim();
        String l = link == null ? "" : link.trim();
        String n = note == null || note.isBlank() ? null : note.trim();
        if (m.equals("IN_PERSON")) {
            if (p.isEmpty()) {
                throw new IllegalArgumentException("Write where the session will take place");
            }
            return new String[]{m, p, null, n};
        }
        if (m.equals("ONLINE")) {
            if (!isMeetingLink(l)) {
                throw new IllegalArgumentException("Add a Discord, Microsoft Teams or Zoom link");
            }
            return new String[]{m, null, l, n};
        }
        throw new IllegalArgumentException("Choose whether the session is in person or online");
    }

    public static boolean isMeetingLink(String link) {
        if (link == null || link.isBlank()) {
            return false;
        }
        try {
            URI uri = new URI(link.trim());
            String host = uri.getHost();
            if (!"https".equalsIgnoreCase(uri.getScheme()) || host == null) {
                return false;
            }
            String h = host.toLowerCase(Locale.ROOT);
            return MEETING_HOSTS.stream().anyMatch(allowed -> h.equals(allowed) || h.endsWith("." + allowed));
        } catch (URISyntaxException e) {
            return false;
        }
    }

    /**
     * Mentors see requests addressed to them; students see their own requests; the admin follows every booking on
     * the platform (read only: deciding, completing and cancelling stay with the mentor and the student).
     */
    @GetMapping
    public List<Map<String, Object>> mine(Authentication a) {
        Map<String, Object> user = me.get(a);
        if ("ADMIN".equals(user.get("role"))) {
            return db.queryForList(LIST_SQL + "1=1 ORDER BY b.requested_at DESC LIMIT 500");
        }
        long id = ((Number) user.get("id")).longValue();
        String column = "MENTOR".equals(user.get("role")) ? "b.mentor_id" : "b.student_id";
        return db.queryForList(LIST_SQL + column + "=? ORDER BY b.requested_at DESC", id);
    }

    @PostMapping
    @PreAuthorize("hasRole('STUDENT')")
    @Transactional
    public Map<String, Object> request(@Valid @RequestBody Request r, Authentication a) {
        long student = me.id(a);

        // Lock the slot row: a concurrent request for the same slot waits here, then sees BOOKED and fails.
        List<Map<String, Object>> slots = db.queryForList(
                "SELECT id,mentor_id,slot_status FROM availability_slots WHERE id=? FOR UPDATE", r.slotId());
        if (slots.isEmpty()) {
            throw new IllegalArgumentException("Availability slot not found");
        }
        Map<String, Object> slot = slots.get(0);
        long slotMentor = ((Number) slot.get("mentor_id")).longValue();
        if (slotMentor != r.mentorId() || !"AVAILABLE".equals(slot.get("slot_status"))) {
            throw new IllegalArgumentException("This slot is no longer available");
        }
        // Compare with the application clock (the same clock used when the slot was created), not the
        // database NOW(), so a different MySQL server time zone cannot make a started slot bookable.
        Integer inFuture = db.queryForObject(
                "SELECT COUNT(*) FROM availability_slots WHERE id=? AND starts_at>?", Integer.class,
                r.slotId(), LocalDateTime.now());
        if (inFuture == null || inFuture == 0) {
            throw new IllegalArgumentException("This slot has already started");
        }
        Integer activeMentor = db.queryForObject(
                "SELECT COUNT(*) FROM users WHERE id=? AND role='MENTOR' AND account_status='ACTIVE' AND deleted_at IS NULL",
                Integer.class, r.mentorId());
        if (activeMentor == null || activeMentor == 0) {
            throw new IllegalArgumentException("This mentor is not available");
        }
        Integer teaches = db.queryForObject(
                "SELECT COUNT(*) FROM mentor_courses WHERE mentor_id=? AND course_id=?",
                Integer.class, r.mentorId(), r.courseId());
        if (teaches == null || teaches == 0) {
            throw new IllegalArgumentException("Mentor does not teach this course");
        }
        // A student cannot hold two active sessions at overlapping times, even with different mentors.
        Integer clash = db.queryForObject(
                "SELECT COUNT(*) FROM bookings b JOIN availability_slots s ON s.id=b.slot_id"
                        + " JOIN availability_slots t ON t.id=?"
                        + " WHERE b.student_id=? AND b.booking_status IN ('PENDING','ACCEPTED')"
                        + " AND s.starts_at<t.ends_at AND s.ends_at>t.starts_at",
                Integer.class, r.slotId(), student);
        if (clash != null && clash > 0) {
            throw new IllegalArgumentException("You already have a session at this time");
        }

        KeyHolder keys = new GeneratedKeyHolder();
        db.update(con -> {
            PreparedStatement ps = con.prepareStatement(
                    "INSERT INTO bookings(student_id,mentor_id,course_id,slot_id,topic_note) VALUES(?,?,?,?,?)",
                    new String[]{"id"});
            ps.setLong(1, student);
            ps.setLong(2, r.mentorId());
            ps.setLong(3, r.courseId());
            ps.setLong(4, r.slotId());
            ps.setString(5, r.topicNote());
            return ps;
        }, keys);
        long bookingId = keys.getKey().longValue();

        db.update("UPDATE availability_slots SET slot_status='BOOKED' WHERE id=?", r.slotId());
        notifications.send(r.mentorId(), "You received a new mentoring request", bookingId);
        return Map.of("message", "Booking request sent");
    }

    /** Mentor accepts or rejects a PENDING request. Rejecting frees the slot again. */
    @PatchMapping("/{id}")
    @PreAuthorize("hasRole('MENTOR')")
    @Transactional
    public Map<String, Object> decide(@PathVariable long id, @Valid @RequestBody Decision d, Authentication a) {
        long mentor = me.id(a);
        List<Map<String, Object>> rows = db.queryForList(
                "SELECT slot_id,student_id,booking_status FROM bookings WHERE id=? AND mentor_id=? FOR UPDATE", id, mentor);
        if (rows.isEmpty()) {
            throw new IllegalArgumentException("Booking not found");
        }
        Map<String, Object> booking = rows.get(0);
        String action = d.decision().trim().toUpperCase(Locale.ROOT);
        if (!"PENDING".equals(String.valueOf(booking.get("booking_status")))) {
            throw new IllegalArgumentException("Only pending requests can be decided");
        }
        if (!List.of("ACCEPTED", "REJECTED").contains(action)) {
            throw new IllegalArgumentException("Decision must be ACCEPTED or REJECTED");
        }
        if (action.equals("ACCEPTED")) {
            String[] meeting = checkMeeting(d.meetingMode(), d.meetingPlace(), d.meetingLink(), d.mentorNote());
            db.update("UPDATE bookings SET booking_status='ACCEPTED',decided_at=NOW(),"
                            + "meeting_mode=?,meeting_place=?,meeting_link=?,mentor_note=? WHERE id=?",
                    meeting[0], meeting[1], meeting[2], meeting[3], id);
        } else {
            String note = d.mentorNote() == null || d.mentorNote().isBlank() ? null : d.mentorNote().trim();
            db.update("UPDATE bookings SET booking_status='REJECTED',decided_at=NOW(),mentor_note=? WHERE id=?", note, id);
            db.update("UPDATE availability_slots SET slot_status='AVAILABLE' WHERE id=?", booking.get("slot_id"));
        }
        long student = ((Number) booking.get("student_id")).longValue();
        notifications.send(student, "Your mentoring request was " + action.toLowerCase(Locale.ROOT), id);
        return Map.of("message", "Booking " + action.toLowerCase(Locale.ROOT));
    }

    /** The mentor can change where or how an accepted session takes place; the student is told. */
    @PatchMapping("/{id}/meeting")
    @PreAuthorize("hasRole('MENTOR')")
    @Transactional
    public Map<String, Object> meeting(@PathVariable long id, @Valid @RequestBody Meeting body, Authentication a) {
        String[] meeting = checkMeeting(body.meetingMode(), body.meetingPlace(), body.meetingLink(), body.mentorNote());
        int updated = db.update(
                "UPDATE bookings SET meeting_mode=?,meeting_place=?,meeting_link=?,mentor_note=? "
                        + "WHERE id=? AND mentor_id=? AND booking_status='ACCEPTED'",
                meeting[0], meeting[1], meeting[2], meeting[3], id, me.id(a));
        if (updated == 0) {
            throw new IllegalArgumentException("Accepted booking not found");
        }
        Long student = db.queryForObject("SELECT student_id FROM bookings WHERE id=?", Long.class, id);
        notifications.send(student, "The meeting details of your session were updated", id);
        return Map.of("message", "Meeting details saved");
    }

    @PatchMapping("/{id}/complete")
    @PreAuthorize("hasRole('MENTOR')")
    @Transactional
    public Map<String, Object> complete(@PathVariable long id, Authentication a) {
        int updated = db.update(
                "UPDATE bookings SET booking_status='COMPLETED',completed_at=NOW() WHERE id=? AND mentor_id=? AND booking_status='ACCEPTED'",
                id, me.id(a));
        if (updated == 0) {
            throw new IllegalArgumentException("Accepted booking not found");
        }
        Long student = db.queryForObject("SELECT student_id FROM bookings WHERE id=?", Long.class, id);
        notifications.send(student, "Your mentoring session has been marked completed", id);
        return Map.of("message", "Session marked completed");
    }

    /** A student can cancel their own PENDING or ACCEPTED booking; the slot becomes available again. */
    @PatchMapping("/{id}/cancel")
    @PreAuthorize("hasRole('STUDENT')")
    @Transactional
    public Map<String, Object> cancel(@PathVariable long id, Authentication a) {
        List<Map<String, Object>> rows = db.queryForList(
                "SELECT slot_id,mentor_id FROM bookings WHERE id=? AND student_id=? AND booking_status IN ('PENDING','ACCEPTED') FOR UPDATE",
                id, me.id(a));
        if (rows.isEmpty()) {
            throw new IllegalArgumentException("Booking cannot be cancelled");
        }
        Map<String, Object> booking = rows.get(0);
        db.update("UPDATE bookings SET booking_status='CANCELLED' WHERE id=?", id);
        db.update("UPDATE availability_slots SET slot_status='AVAILABLE' WHERE id=?", booking.get("slot_id"));
        long mentor = ((Number) booking.get("mentor_id")).longValue();
        notifications.send(mentor, "A student cancelled a mentoring request", id);
        return Map.of("message", "Booking cancelled");
    }
}
