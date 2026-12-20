package edu.uqu.hub.admin;

import edu.uqu.hub.security.EmailPolicy;
import edu.uqu.hub.security.PasswordRules;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {
    private final JdbcTemplate db;
    private final PasswordEncoder encoder;
    private final EmailPolicy emails;

    public AdminController(JdbcTemplate db, PasswordEncoder encoder, EmailPolicy emails) {
        this.db = db;
        this.encoder = encoder;
        this.emails = emails;
    }

    public record CreateUser(
            @NotBlank @Size(max = 120) String fullName,
            @NotBlank @Email @Size(max = 190) String email,
            @NotBlank @Size(min = 8, max = 72) @Pattern(regexp = PasswordRules.REGEX, message = PasswordRules.MESSAGE) String password,
            @NotBlank String role) {}

    @GetMapping("/stats")
    public Map<String, Object> stats() {
        return Map.of(
                "users", db.queryForObject("SELECT COUNT(*) FROM users WHERE deleted_at IS NULL", Integer.class),
                "mentorsPending", db.queryForObject("SELECT COUNT(*) FROM users WHERE role='MENTOR' AND account_status='PENDING' AND deleted_at IS NULL", Integer.class),
                "bookings", db.queryForObject("SELECT COUNT(*) FROM bookings", Integer.class),
                "resourcesPending", db.queryForObject("SELECT COUNT(*) FROM resources WHERE moderation_status='PENDING'", Integer.class));
    }

    @GetMapping("/users")
    public List<Map<String, Object>> users() {
        return db.queryForList("SELECT id,full_name,university_email,role,account_status,created_at FROM users WHERE deleted_at IS NULL ORDER BY created_at DESC");
    }

    @PostMapping("/users")
    @Transactional
    public Map<String, Object> createUser(@Valid @RequestBody CreateUser request) {
        String role = request.role().trim().toUpperCase(Locale.ROOT);
        if (!Set.of("STUDENT", "MENTOR").contains(role)) {
            throw new IllegalArgumentException("Role must be STUDENT or MENTOR");
        }
        String email = emails.normalize(request.email());
        if (!emails.isAllowed(email)) {
            throw new IllegalArgumentException("Use a UQU university email address");
        }
        String status = role.equals("MENTOR") ? "PENDING" : "ACTIVE";
        db.update("INSERT INTO users(full_name,university_email,password_hash,role,account_status) VALUES(?,?,?,?,?)",
                request.fullName().trim(), email, encoder.encode(request.password()), role, status);
        Long id = db.queryForObject("SELECT id FROM users WHERE university_email=?", Long.class, email);
        if (role.equals("MENTOR")) {
            db.update("INSERT INTO mentor_profiles(user_id,bio,academic_year) VALUES(?,?,?)", id, "", 1);
        }
        return Map.of("message", role.equals("MENTOR")
                ? "Mentor account created and is awaiting approval"
                : "Student account created", "id", id, "status", status);
    }

    @DeleteMapping("/users/{id}")
    @Transactional
    public Map<String, Object> deleteUser(@PathVariable long id) {
        int updated = db.update("UPDATE users SET deleted_at=NOW(), account_status='SUSPENDED' WHERE id=? AND role<>'ADMIN' AND deleted_at IS NULL", id);
        if (updated == 0) {
            throw new IllegalArgumentException("User not found or cannot be deleted");
        }
        return Map.of("message", "User account deleted");
    }

    @PatchMapping("/users/{id}/status")
    public Map<String, Object> status(@PathVariable long id, @RequestParam String value) {
        if (!Set.of("ACTIVE", "SUSPENDED").contains(value)) {
            throw new IllegalArgumentException("Status must be ACTIVE or SUSPENDED");
        }
        // A pending mentor is activated only through approval, never through a status change.
        int updated = db.update("UPDATE users SET account_status=? WHERE id=? AND role<>'ADMIN' AND account_status<>'PENDING' AND deleted_at IS NULL", value, id);
        if (updated == 0) throw new IllegalArgumentException("User not found or cannot be updated");
        return Map.of("message", "User status updated");
    }

    @GetMapping("/mentors/pending")
    public List<Map<String, Object>> pending() {
        return db.queryForList("SELECT u.id,u.full_name,u.university_email,mp.bio,mp.academic_year FROM users u JOIN mentor_profiles mp ON mp.user_id=u.id WHERE u.role='MENTOR' AND u.account_status='PENDING' AND u.deleted_at IS NULL");
    }

    @PatchMapping("/mentors/{id}/approve")
    public Map<String, Object> approve(@PathVariable long id) {
        int updated = db.update("UPDATE users SET account_status='ACTIVE' WHERE id=? AND role='MENTOR' AND account_status='PENDING' AND deleted_at IS NULL", id);
        if (updated == 0) {
            throw new IllegalArgumentException("Mentor not found");
        }
        db.update("UPDATE mentor_profiles SET approved_at=NOW() WHERE user_id=?", id);
        return Map.of("message", "Mentor approved");
    }

    @GetMapping("/resources/pending")
    public List<Map<String, Object>> pendingResources() {
        return db.queryForList("SELECT r.id,r.title,r.category,r.original_file_name,r.uploaded_at,c.course_code,c.name course_name,c.name_ar course_name_ar FROM resources r JOIN courses c ON c.id=r.course_id WHERE r.moderation_status='PENDING' ORDER BY r.uploaded_at");
    }

    public record ApproveResources(@NotEmpty @Size(max = 500) List<Long> ids) {}

    /**
     * Approves, in one step, the pending resources the admin has on screen. Only the listed ids are touched, so a file
     * uploaded after the page was opened is never approved without being seen.
     */
    @PatchMapping("/resources/approve-all")
    public Map<String, Object> approveAll(@Valid @RequestBody ApproveResources body) {
        String marks = String.join(",", Collections.nCopies(body.ids().size(), "?"));
        int approved = db.update("UPDATE resources SET moderation_status='APPROVED' WHERE moderation_status='PENDING' AND id IN ("
                + marks + ")", body.ids().toArray());
        return Map.of("message", "Pending resources approved", "approved", approved);
    }

    @PatchMapping("/resources/{id}")
    public Map<String, Object> moderate(@PathVariable long id, @RequestParam String status) {
        if (!Set.of("APPROVED", "REMOVED").contains(status)) throw new IllegalArgumentException("Status must be APPROVED or REMOVED");
        int updated = db.update("UPDATE resources SET moderation_status=? WHERE id=?", status, id);
        if (updated == 0) {
            throw new IllegalArgumentException("Resource not found");
        }
        return Map.of("message", "Resource moderated");
    }
}
