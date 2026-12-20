package edu.uqu.hub.mentor;

import edu.uqu.hub.security.CurrentUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.time.LocalDateTime;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/mentors")
public class MentorController {

    private final JdbcTemplate db;
    private final CurrentUser me;

    public MentorController(JdbcTemplate db, CurrentUser me) {
        this.db = db;
        this.me = me;
    }

    public record Profile(
        @Size(max = 1000) String bio,
        @Min(1) @Max(6) Integer academicYear,
        List<@NotNull @Positive Long> courseIds
    ) {}

    public record Slot(@NotNull LocalDateTime startsAt, @NotNull LocalDateTime endsAt) {}

    @GetMapping
    public List<Map<String, Object>> search(
        @RequestParam(required = false) Long courseId,
        @RequestParam(required = false) String q
    ) {
        String sql = "SELECT u.id,u.full_name,mp.bio,mp.academic_year,"
                + "COALESCE((SELECT AVG(r.score) FROM ratings r WHERE r.mentor_id=u.id),0) average_rating,"
                + "(SELECT COUNT(*) FROM ratings r WHERE r.mentor_id=u.id) rating_count,"
                + "(SELECT COUNT(*) FROM bookings b WHERE b.mentor_id=u.id AND b.booking_status='COMPLETED') completed_sessions,"
                + "(SELECT GROUP_CONCAT(c.course_code ORDER BY c.course_code) FROM mentor_courses mc"
                + " JOIN courses c ON c.id=mc.course_id WHERE mc.mentor_id=u.id) courses"
                + " FROM users u JOIN mentor_profiles mp ON mp.user_id=u.id"
                + " WHERE u.role='MENTOR' AND u.account_status='ACTIVE'"
                + (courseId == null
                        ? ""
                        : " AND EXISTS(SELECT 1 FROM mentor_courses x WHERE x.mentor_id=u.id AND x.course_id=?)")
                + (q == null || q.isBlank() ? "" : " AND u.full_name LIKE ?")
                + " ORDER BY average_rating DESC";
        List<Object> args = new ArrayList<>();
        if (courseId != null) args.add(courseId);
        if (q != null && !q.isBlank()) args.add("%" + q.trim() + "%");
        return db.queryForList(sql, args.toArray());
    }

    @GetMapping("/me")
    @PreAuthorize("hasRole('MENTOR')")
    public Map<String, Object> profile(Authentication a) {
        return db.queryForMap(
            "SELECT mp.user_id,mp.bio,mp.academic_year,"
                + "(SELECT GROUP_CONCAT(course_id) FROM mentor_courses WHERE mentor_id=mp.user_id) course_ids"
                + " FROM mentor_profiles mp WHERE mp.user_id=?",
            me.id(a)
        );
    }

    @PutMapping("/me")
    @PreAuthorize("hasRole('MENTOR')")
    @Transactional
    public Map<String, Object> update(@Valid @RequestBody Profile p, Authentication a) {
        long id = me.id(a);
        db.update("UPDATE mentor_profiles SET bio=?,academic_year=? WHERE user_id=?", p.bio(), p.academicYear(), id);
        db.update("DELETE FROM mentor_courses WHERE mentor_id=?", id);
        if (p.courseIds() != null)
            for (Long c : new LinkedHashSet<>(p.courseIds()))
                db.update("INSERT INTO mentor_courses(mentor_id,course_id) VALUES(?,?)", id, c);
        return Map.of("message", "Mentor profile updated");
    }

    @PostMapping("/me/slots")
    @PreAuthorize("hasRole('MENTOR')")
    @Transactional
    public Map<String, Object> addSlot(@Valid @RequestBody Slot s, Authentication a) {
        if (!s.endsAt().isAfter(s.startsAt()) || s.startsAt().isBefore(LocalDateTime.now()))
            throw new IllegalArgumentException("Choose a future time range");
        long mentor = me.id(a);
        db.queryForObject("SELECT user_id FROM mentor_profiles WHERE user_id=? FOR UPDATE", Long.class, mentor);
        Integer overlap = db.queryForObject(
            "SELECT COUNT(*) FROM availability_slots"
                + " WHERE mentor_id=? AND slot_status<>'UNAVAILABLE' AND starts_at<? AND ends_at>?",
            Integer.class,
            mentor,
            s.endsAt(),
            s.startsAt()
        );
        if (overlap != null && overlap > 0)
            throw new IllegalArgumentException("This time overlaps an existing slot");
        db.update(
            "INSERT INTO availability_slots(mentor_id,starts_at,ends_at) VALUES(?,?,?)",
            mentor,
            s.startsAt(),
            s.endsAt()
        );
        return Map.of("message", "Availability added");
    }

    @GetMapping("/{mentorId}/slots")
    public List<Map<String, Object>> publicSlots(@PathVariable long mentorId) {
        return db.queryForList(
            "SELECT id,mentor_id,starts_at,ends_at,slot_status FROM availability_slots"
                + " WHERE mentor_id=? AND slot_status='AVAILABLE' AND starts_at>? ORDER BY starts_at",
            mentorId,
            LocalDateTime.now()
        );
    }

    /**
     * A mentor's ratings and comments, newest first, for every signed-in user. The student's name is left out on
     * purpose: the review is about the session, not about who wrote it.
     */
    @GetMapping("/{mentorId}/reviews")
    public List<Map<String, Object>> reviews(@PathVariable long mentorId) {
        return db.queryForList(
            "SELECT r.score,r.comment,r.created_at,c.course_code,c.name course_name,c.name_ar course_name_ar"
                + " FROM ratings r JOIN bookings b ON b.id=r.booking_id JOIN courses c ON c.id=b.course_id"
                + " WHERE r.mentor_id=? ORDER BY r.created_at DESC, r.id DESC LIMIT 50",
            mentorId
        );
    }

    @GetMapping("/me/slots")
    @PreAuthorize("hasRole('MENTOR')")
    public List<Map<String, Object>> mySlots(Authentication a) {
        return db.queryForList("SELECT * FROM availability_slots WHERE mentor_id=? ORDER BY starts_at DESC", me.id(a));
    }

    @DeleteMapping("/me/slots/{id}")
    @PreAuthorize("hasRole('MENTOR')")
    public Map<String, Object> deleteSlot(@PathVariable long id, Authentication a) {
        long mentor = me.id(a);
        int n = db.update(
            "DELETE FROM availability_slots WHERE id=? AND mentor_id=? AND slot_status='AVAILABLE'"
                + " AND NOT EXISTS(SELECT 1 FROM bookings b WHERE b.slot_id=availability_slots.id)",
            id,
            mentor
        );
        if (n == 0) n = db.update(
            "UPDATE availability_slots SET slot_status='UNAVAILABLE'"
                + " WHERE id=? AND mentor_id=? AND slot_status='AVAILABLE'",
            id,
            mentor
        );
        if (n == 0) throw new IllegalArgumentException("Slot is unavailable or already booked");
        return Map.of("message", "Slot removed");
    }
}
