package edu.uqu.hub.integration;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.jayway.jsonpath.JsonPath;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;

/**
 * Base class for the integration tests. They start the whole Spring application (security filters, controllers,
 * validation, JDBC) against an in-memory H2 database (profile "test") and call it through MockMvc, so every
 * request goes through the same filter chain as a real browser request.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
abstract class AbstractIntegrationTest {
    protected static final String PASSWORD = "Passw0rd!123";
    private static final ObjectMapper MAPPER = new ObjectMapper();

    @Autowired
    protected MockMvc mvc;
    @Autowired
    protected JdbcTemplate db;
    @Autowired
    protected PasswordEncoder encoder;

    /** Every test starts from an empty database (the four seed courses stay). */
    @BeforeEach
    void cleanDatabase() {
        for (String table : List.of("notifications", "ratings", "bookings", "resources",
                "availability_slots", "mentor_courses", "mentor_profiles", "users")) {
            db.update("DELETE FROM " + table);
        }
    }

    protected static String json(Object value) {
        try {
            return MAPPER.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Inserts a user directly in the database with the shared test password. Mentors also get a profile row. */
    protected long createUser(String email, String role, String status) {
        db.update("INSERT INTO users(full_name,university_email,password_hash,role,account_status) VALUES(?,?,?,?,?)",
                "Test " + role, email, encoder.encode(PASSWORD), role, status);
        Long id = db.queryForObject("SELECT id FROM users WHERE university_email=?", Long.class, email);
        if ("MENTOR".equals(role)) {
            db.update("INSERT INTO mentor_profiles(user_id,bio,academic_year) VALUES(?,?,?)", id, "Test bio", 3);
        }
        return id;
    }

    protected long courseId(String code) {
        Long id = db.queryForObject("SELECT id FROM courses WHERE course_code=?", Long.class, code);
        return id;
    }

    protected ResultActions attemptLogin(String email, String password) throws Exception {
        return mvc.perform(post("/api/auth/login").with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(json(Map.of("email", email, "password", password))));
    }

    /** Logs in through the real endpoint and returns the session a browser would keep in its cookie. */
    protected MockHttpSession login(String email) throws Exception {
        MvcResult result = attemptLogin(email, PASSWORD).andExpect(status().isOk()).andReturn();
        return (MockHttpSession) result.getRequest().getSession(false);
    }

    protected ResultActions upload(MockHttpSession session, String fileName, String contentType, byte[] content,
                                   long courseId, String title) throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", fileName, contentType, content);
        return mvc.perform(multipart("/api/resources").file(file)
                .param("courseId", String.valueOf(courseId))
                .param("title", title)
                .session(session)
                .with(csrf()));
    }

    protected static byte[] pdfBytes() {
        return "%PDF-1.4\n% UQU-Hub test document\n".getBytes(StandardCharsets.US_ASCII);
    }

    protected static long idFrom(MvcResult result, String jsonPath) throws Exception {
        Number n = JsonPath.read(result.getResponse().getContentAsString(), jsonPath);
        return n.longValue();
    }
}
