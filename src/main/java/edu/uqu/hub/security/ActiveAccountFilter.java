package edu.uqu.hub.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * Makes suspension and deletion take effect immediately: a user who is already signed in loses their session
 * on the next API request once an admin suspends or deletes the account.
 */
final class ActiveAccountFilter extends OncePerRequestFilter {
    private final JdbcTemplate db;

    ActiveAccountFilter(JdbcTemplate db) {
        this.db = db;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        boolean signedIn = auth != null && auth.isAuthenticated() && !(auth instanceof AnonymousAuthenticationToken);
        if (signedIn && request.getRequestURI().startsWith("/api/")) {
            Integer active = db.queryForObject(
                    "SELECT COUNT(*) FROM users WHERE university_email=? AND account_status='ACTIVE' AND deleted_at IS NULL",
                    Integer.class, auth.getName());
            if (active == null || active == 0) {
                HttpSession session = request.getSession(false);
                if (session != null) {
                    session.invalidate();
                }
                SecurityContextHolder.clearContext();
                response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                response.setContentType("application/json");
                response.setCharacterEncoding(StandardCharsets.UTF_8.name());
                response.getWriter().write("{\"error\":\"Your account is no longer active\"}");
                return;
            }
        }
        chain.doFilter(request, response);
    }
}
