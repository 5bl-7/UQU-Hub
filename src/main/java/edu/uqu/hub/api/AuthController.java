package edu.uqu.hub.api;

import edu.uqu.hub.security.EmailPolicy;
import edu.uqu.hub.security.LoginAttemptService;
import edu.uqu.hub.security.PasswordRules;
import edu.uqu.hub.security.TooManyAttemptsException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Locale;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private static final String USER_BY_EMAIL =
            "SELECT id,full_name,university_email,role,account_status FROM users WHERE university_email=? AND deleted_at IS NULL";

    private final JdbcTemplate db;
    private final PasswordEncoder encoder;
    private final AuthenticationManager manager;
    private final EmailPolicy emails;
    private final LoginAttemptService attempts;

    public AuthController(JdbcTemplate db, PasswordEncoder encoder, AuthenticationManager manager,
                          EmailPolicy emails, LoginAttemptService attempts) {
        this.db = db;
        this.encoder = encoder;
        this.manager = manager;
        this.emails = emails;
        this.attempts = attempts;
    }

    public record Register(
            @NotBlank @Size(max = 120) String fullName,
            @NotBlank @Email @Size(max = 190) String email,
            @NotBlank @Size(min = 8, max = 72) @Pattern(regexp = PasswordRules.REGEX, message = PasswordRules.MESSAGE) String password,
            @NotBlank String role) {}

    public record Login(@NotBlank @Email String email, @NotBlank String password) {}

    /** Self-registration. Only STUDENT and MENTOR can be requested; mentors stay PENDING until an admin approves. */
    @PostMapping("/register")
    @Transactional
    public Map<String, Object> register(@Valid @RequestBody Register r) {
        String role = r.role().trim().toUpperCase(Locale.ROOT);
        if (!List.of("STUDENT", "MENTOR").contains(role)) {
            throw new IllegalArgumentException("Role must be STUDENT or MENTOR");
        }
        String email = emails.normalize(r.email());
        if (!emails.isAllowed(email)) {
            throw new IllegalArgumentException("Use your UQU university email");
        }
        boolean mentor = role.equals("MENTOR");
        db.update("INSERT INTO users(full_name,university_email,password_hash,role,account_status) VALUES(?,?,?,?,?)",
                r.fullName().trim(), email, encoder.encode(r.password()), role, mentor ? "PENDING" : "ACTIVE");
        Long id = db.queryForObject("SELECT id FROM users WHERE university_email=?", Long.class, email);
        if (mentor) {
            db.update("INSERT INTO mentor_profiles(user_id,bio,academic_year) VALUES(?,?,?)", id, "", 1);
        }
        return Map.of("message", mentor
                ? "Registration submitted. Mentor approval is required."
                : "Account created. Please sign in.");
    }

    @PostMapping("/login")
    public Map<String, Object> login(@Valid @RequestBody Login l, HttpServletRequest request) {
        String email = emails.normalize(l.email());
        if (attempts.isBlocked(email)) {
            throw new TooManyAttemptsException("Too many failed sign-in attempts. Please try again later.");
        }
        Authentication auth;
        try {
            auth = manager.authenticate(new UsernamePasswordAuthenticationToken(email, l.password()));
        } catch (DisabledException e) {
            throw e; // pending / suspended / deleted account: not a password-guessing attempt
        } catch (AuthenticationException e) {
            attempts.recordFailure(email);
            throw e;
        }
        attempts.recordSuccess(email);

        // Session-fixation defence: never keep a session id that existed before authentication.
        if (request.getSession(false) != null) {
            request.changeSessionId();
        }
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(auth);
        SecurityContextHolder.setContext(context);
        HttpSession session = request.getSession(true);
        session.setAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY, context);
        return db.queryForMap(USER_BY_EMAIL, auth.getName());
    }

    @GetMapping("/me")
    public Map<String, Object> me(Authentication a) {
        return db.queryForMap(USER_BY_EMAIL, a.getName());
    }
}
