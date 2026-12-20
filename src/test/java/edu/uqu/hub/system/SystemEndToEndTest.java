package edu.uqu.hub.system;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.ByteArrayOutputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;

/**
 * Automated system (end-to-end) test.
 *
 * <p>Unlike the integration tests (which call the application in-process through MockMvc), this test starts the
 * real embedded Tomcat server on a random port and talks to it over real HTTP, exactly like a browser does:
 * cookies (session + XSRF-TOKEN), the CSRF header, JSON bodies and a multipart file upload. Each actor (student,
 * mentor, admin) has its own {@link Browser} with its own cookie jar.
 *
 * <p>It runs the complete main workflow of the system and the main invalid cases, so it doubles as an automated
 * rehearsal of the live demo.
 */
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class SystemEndToEndTest {
    private static final String PASSWORD = "Passw0rd!123";
    private static final ObjectMapper JSON = new ObjectMapper();
    private static final DateTimeFormatter ISO = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");

    @LocalServerPort
    int port;
    @Autowired
    JdbcTemplate db;
    @Autowired
    PasswordEncoder encoder;

    @BeforeEach
    void cleanDatabase() {
        for (String table : List.of("notifications", "ratings", "bookings", "resources",
                "availability_slots", "mentor_courses", "mentor_profiles", "users")) {
            db.update("DELETE FROM " + table);
        }
    }

    // ------------------------------------------------------------------ the main workflow

    @Test
    void completeWorkflowOverRealHttp() throws Exception {
        Browser admin = new Browser();
        Browser mentor = new Browser();
        Browser student = new Browser();

        // 0. The application is up and serves the web interface.
        Reply page = student.get("/");
        assertThat(page.status).isEqualTo(200);
        assertThat(page.text()).contains("UQU");
        assertThat(student.get("/api/health").json().get("status").asText()).isEqualTo("UP");
        mentor.get("/");
        admin.get("/");

        // An administrator account exists (in production it is created by AdminBootstrap from ADMIN_EMAIL).
        db.update("INSERT INTO users(full_name,university_email,password_hash,role,account_status) VALUES(?,?,?,?,?)",
                "System Admin", "admin.e2e@uqu.edu.sa", encoder.encode(PASSWORD), "ADMIN", "ACTIVE");

        // 1. A student and a mentor register with their university e-mail.
        assertThat(student.post("/api/auth/register", Map.of("fullName", "Sara Student",
                "email", "sara.e2e@st.uqu.edu.sa", "password", PASSWORD, "role", "STUDENT")).status).isEqualTo(200);
        assertThat(mentor.post("/api/auth/register", Map.of("fullName", "Majed Mentor",
                "email", "majed.e2e@uqu.edu.sa", "password", PASSWORD, "role", "MENTOR")).status).isEqualTo(200);

        // 2. The mentor cannot sign in before an admin approves the account.
        assertThat(mentor.login("majed.e2e@uqu.edu.sa").status).isEqualTo(401);

        // 3. The admin signs in, sees the pending mentor and approves it.
        assertThat(admin.login("admin.e2e@uqu.edu.sa").status).isEqualTo(200);
        JsonNode pending = admin.get("/api/admin/mentors/pending").json();
        assertThat(pending).hasSize(1);
        long mentorId = pending.get(0).get("id").asLong();
        assertThat(admin.patch("/api/admin/mentors/" + mentorId + "/approve", null).status).isEqualTo(200);

        // 4. The mentor signs in, chooses a course and publishes an availability slot.
        assertThat(mentor.login("majed.e2e@uqu.edu.sa").status).isEqualTo(200);
        long databaseCourse = courseIdByCode(student.get("/api/courses").json(), "DS2201");
        assertThat(mentor.put("/api/mentors/me", Map.of("bio", "Database systems tutor",
                "academicYear", 4, "courseIds", List.of(databaseCourse))).status).isEqualTo(200);
        LocalDateTime start = LocalDateTime.now().plusDays(2).withHour(10).withMinute(0).withSecond(0).withNano(0);
        assertThat(mentor.post("/api/mentors/me/slots", Map.of("startsAt", ISO.format(start),
                "endsAt", ISO.format(start.plusHours(1)))).status).isEqualTo(200);

        // 5. The student signs in, searches mentors by course, opens the mentor's slots and requests a session.
        assertThat(student.login("sara.e2e@st.uqu.edu.sa").status).isEqualTo(200);
        JsonNode mentors = student.get("/api/mentors?courseId=" + databaseCourse).json();
        assertThat(mentors).hasSize(1);
        assertThat(mentors.get(0).get("id").asLong()).isEqualTo(mentorId);
        JsonNode slots = student.get("/api/mentors/" + mentorId + "/slots").json();
        assertThat(slots).hasSize(1);
        long slotId = slots.get(0).get("id").asLong();
        Reply booked = student.post("/api/bookings", Map.of("mentorId", mentorId, "courseId", databaseCourse,
                "slotId", slotId, "topicNote", "Normalization and ER diagrams"));
        assertThat(booked.status).isEqualTo(200);

        // The slot is now taken: a second request for the same slot is refused.
        assertThat(student.post("/api/bookings", Map.of("mentorId", mentorId, "courseId", databaseCourse,
                "slotId", slotId)).status).isEqualTo(400);

        // 6. The mentor is notified, accepts the request and later marks the session completed.
        assertThat(mentor.get("/api/notifications").json()).isNotEmpty();
        JsonNode requests = mentor.get("/api/bookings").json();
        assertThat(requests).hasSize(1);
        assertThat(requests.get(0).get("booking_status").asText()).isEqualTo("PENDING");
        long bookingId = requests.get(0).get("id").asLong();
        // Accepting without saying where the session happens is refused; an online Teams link is accepted.
        assertThat(mentor.patch("/api/bookings/" + bookingId, Map.of("decision", "ACCEPTED")).status).isEqualTo(400);
        assertThat(mentor.patch("/api/bookings/" + bookingId, Map.of("decision", "ACCEPTED", "meetingMode", "ONLINE",
                "meetingLink", "https://teams.microsoft.com/l/meetup-join/uqu-hub-demo")).status).isEqualTo(200);
        JsonNode accepted = student.get("/api/bookings").json().get(0);
        assertThat(accepted.get("meeting_mode").asText()).isEqualTo("ONLINE");
        assertThat(accepted.get("meeting_link").asText()).isEqualTo("https://teams.microsoft.com/l/meetup-join/uqu-hub-demo");
        assertThat(mentor.patch("/api/bookings/" + bookingId + "/complete", null).status).isEqualTo(200);

        // 7. The student sees the completed session and rates it; the rating appears in the mentor search.
        assertThat(student.get("/api/bookings").json().get(0).get("booking_status").asText()).isEqualTo("COMPLETED");
        assertThat(student.post("/api/ratings", Map.of("bookingId", bookingId, "score", 5,
                "comment", "Very clear explanation")).status).isEqualTo(200);
        assertThat(student.get("/api/mentors?courseId=" + databaseCourse).json().get(0)
                .get("average_rating").asDouble()).isEqualTo(5.0);

        // 8. The mentor uploads a course resource; it stays hidden until the admin approves it.
        byte[] pdf = "%PDF-1.4\n% UQU-Hub end-to-end test document\n".getBytes(StandardCharsets.US_ASCII);
        assertThat(mentor.upload(databaseCourse, "ER diagram notes", "er-notes.pdf", "application/pdf", pdf).status)
                .isEqualTo(200);
        assertThat(student.get("/api/resources").json()).isEmpty();
        JsonNode pendingResources = admin.get("/api/admin/resources/pending").json();
        assertThat(pendingResources).hasSize(1);
        long resourceId = pendingResources.get(0).get("id").asLong();
        assertThat(admin.patch("/api/admin/resources/" + resourceId + "?status=APPROVED", null).status)
                .isEqualTo(200);

        // 9. The student finds the approved resource and downloads exactly the uploaded bytes.
        assertThat(student.get("/api/resources?courseId=" + databaseCourse).json()).hasSize(1);
        Reply download = student.get("/api/resources/" + resourceId + "/download");
        assertThat(download.status).isEqualTo(200);
        assertThat(download.body).containsExactly(pdf);

        // 10. The data really is in the database.
        assertThat(db.queryForObject("SELECT booking_status FROM bookings WHERE id=?", String.class, bookingId))
                .isEqualTo("COMPLETED");
        assertThat(db.queryForObject("SELECT COUNT(*) FROM ratings WHERE booking_id=?", Integer.class, bookingId))
                .isEqualTo(1);

        // 11. Logging out ends the session.
        assertThat(student.post("/api/auth/logout", null).status).isEqualTo(204);
        assertThat(student.get("/api/auth/me").status).isEqualTo(401);
    }

    // ------------------------------------------------------------------ invalid and error cases

    @Test
    void invalidAndUnauthorizedRequestsAreRejectedOverRealHttp() throws Exception {
        Browser visitor = new Browser();
        visitor.get("/");

        // Weak password: rejected by validation with a field error.
        Reply weak = visitor.post("/api/auth/register", Map.of("fullName", "Weak Password",
                "email", "weak.e2e@st.uqu.edu.sa", "password", "password", "role", "STUDENT"));
        assertThat(weak.status).isEqualTo(400);
        assertThat(weak.json().get("fieldErrors").has("password")).isTrue();

        // Non-university e-mail: rejected.
        assertThat(visitor.post("/api/auth/register", Map.of("fullName", "Outsider",
                "email", "someone@gmail.com", "password", PASSWORD, "role", "STUDENT")).status).isEqualTo(400);

        // Protected data without signing in: 401.
        assertThat(visitor.get("/api/bookings").status).isEqualTo(401);

        // A state-changing request without the CSRF token: 403.
        assertThat(visitor.postWithoutCsrf("/api/auth/register", Map.of("fullName", "No Token",
                "email", "notoken.e2e@st.uqu.edu.sa", "password", PASSWORD, "role", "STUDENT")).status)
                .isEqualTo(403);

        // A signed-in student cannot use admin or mentor functions: 403.
        assertThat(visitor.post("/api/auth/register", Map.of("fullName", "Sara Student",
                "email", "sara2.e2e@st.uqu.edu.sa", "password", PASSWORD, "role", "STUDENT")).status).isEqualTo(200);
        assertThat(visitor.login("sara2.e2e@st.uqu.edu.sa").status).isEqualTo(200);
        assertThat(visitor.get("/api/admin/stats").status).isEqualTo(403);
        long course = courseIdByCode(visitor.get("/api/courses").json(), "CS2105");
        assertThat(visitor.upload(course, "Not allowed", "notes.pdf", "application/pdf",
                "%PDF-1.4\n".getBytes(StandardCharsets.US_ASCII)).status).isEqualTo(403);

        // A mentor cannot upload an executable disguised as a PDF.
        db.update("INSERT INTO users(full_name,university_email,password_hash,role,account_status) VALUES(?,?,?,?,?)",
                "Active Mentor", "mentor2.e2e@uqu.edu.sa", encoder.encode(PASSWORD), "MENTOR", "ACTIVE");
        Long mentorId = db.queryForObject("SELECT id FROM users WHERE university_email=?", Long.class,
                "mentor2.e2e@uqu.edu.sa");
        db.update("INSERT INTO mentor_profiles(user_id,bio,academic_year) VALUES(?,?,?)", mentorId, "", 3);
        Browser mentor = new Browser();
        mentor.get("/");
        assertThat(mentor.login("mentor2.e2e@uqu.edu.sa").status).isEqualTo(200);
        byte[] fakePdf = {'M', 'Z', (byte) 0x90, 0, 3, 0, 0, 0};
        Reply rejected = mentor.upload(course, "Fake", "notes.pdf", "application/pdf", fakePdf);
        assertThat(rejected.status).isEqualTo(400);
        assertThat(rejected.json().get("error").asText()).contains("does not match");

        // A slot in the past is refused.
        String past = ISO.format(LocalDateTime.now().minusDays(1));
        String pastEnd = ISO.format(LocalDateTime.now().minusDays(1).plusHours(1));
        assertThat(mentor.post("/api/mentors/me/slots", Map.of("startsAt", past, "endsAt", pastEnd)).status)
                .isEqualTo(400);

        // Nothing invalid reached the database.
        assertThat(db.queryForObject("SELECT COUNT(*) FROM resources", Integer.class)).isZero();
        assertThat(db.queryForObject("SELECT COUNT(*) FROM availability_slots", Integer.class)).isZero();
        assertThat(db.queryForObject("SELECT COUNT(*) FROM users WHERE university_email IN (?,?,?)", Integer.class,
                "weak.e2e@st.uqu.edu.sa", "someone@gmail.com", "notoken.e2e@st.uqu.edu.sa")).isZero();
    }

    // ------------------------------------------------------------------ helpers

    private static long courseIdByCode(JsonNode courses, String code) {
        for (JsonNode c : courses) {
            if (code.equals(c.get("course_code").asText())) {
                return c.get("id").asLong();
            }
        }
        throw new AssertionError("Course " + code + " is not seeded");
    }

    /** The result of one HTTP exchange. */
    private static final class Reply {
        final int status;
        final byte[] body;

        Reply(int status, byte[] body) {
            this.status = status;
            this.body = body;
        }

        String text() {
            return new String(body, StandardCharsets.UTF_8);
        }

        JsonNode json() throws Exception {
            return JSON.readTree(body);
        }
    }

    /**
     * A minimal browser: one HTTP client plus its own cookie jar. Like the real front end (static/js/app.js), it
     * copies the XSRF-TOKEN cookie into the X-XSRF-TOKEN header on every state-changing request.
     */
    private final class Browser {
        private final HttpClient http = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1).build();
        private final Map<String, String> cookies = new LinkedHashMap<>();

        Reply get(String path) throws Exception {
            return send(request(path).GET());
        }

        Reply post(String path, Object body) throws Exception {
            return send(withCsrf(withJson(request(path), "POST", body)));
        }

        Reply postWithoutCsrf(String path, Object body) throws Exception {
            return send(withJson(request(path), "POST", body));
        }

        Reply put(String path, Object body) throws Exception {
            return send(withCsrf(withJson(request(path), "PUT", body)));
        }

        Reply patch(String path, Object body) throws Exception {
            return send(withCsrf(withJson(request(path), "PATCH", body)));
        }

        Reply login(String email) throws Exception {
            return post("/api/auth/login", Map.of("email", email, "password", PASSWORD));
        }

        Reply upload(long courseId, String title, String fileName, String contentType, byte[] content)
                throws Exception {
            String boundary = "----UquHubBoundary" + UUID.randomUUID().toString().replace("-", "");
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            writeField(out, boundary, "courseId", String.valueOf(courseId));
            writeField(out, boundary, "title", title);
            writeField(out, boundary, "description", "Uploaded by the end-to-end test");
            out.write(("--" + boundary + "\r\n"
                    + "Content-Disposition: form-data; name=\"file\"; filename=\"" + fileName + "\"\r\n"
                    + "Content-Type: " + contentType + "\r\n\r\n").getBytes(StandardCharsets.UTF_8));
            out.write(content);
            out.write(("\r\n--" + boundary + "--\r\n").getBytes(StandardCharsets.UTF_8));
            HttpRequest.Builder builder = request("/api/resources")
                    .header("Content-Type", "multipart/form-data; boundary=" + boundary)
                    .POST(HttpRequest.BodyPublishers.ofByteArray(out.toByteArray()));
            return send(withCsrf(builder));
        }

        private void writeField(ByteArrayOutputStream out, String boundary, String name, String value)
                throws Exception {
            out.write(("--" + boundary + "\r\n"
                    + "Content-Disposition: form-data; name=\"" + name + "\"\r\n\r\n"
                    + value + "\r\n").getBytes(StandardCharsets.UTF_8));
        }

        private HttpRequest.Builder request(String path) {
            HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path));
            if (!cookies.isEmpty()) {
                StringBuilder header = new StringBuilder();
                cookies.forEach((name, value) -> header.append(header.length() == 0 ? "" : "; ")
                        .append(name).append('=').append(value));
                builder.header("Cookie", header.toString());
            }
            return builder;
        }

        private HttpRequest.Builder withJson(HttpRequest.Builder builder, String method, Object body)
                throws Exception {
            if (body == null) {
                return builder.method(method, HttpRequest.BodyPublishers.noBody());
            }
            return builder.header("Content-Type", "application/json")
                    .method(method, HttpRequest.BodyPublishers.ofString(JSON.writeValueAsString(body)));
        }

        private HttpRequest.Builder withCsrf(HttpRequest.Builder builder) {
            String token = cookies.get("XSRF-TOKEN");
            if (token != null) {
                builder.header("X-XSRF-TOKEN", java.net.URLDecoder.decode(token, StandardCharsets.UTF_8));
            }
            return builder;
        }

        private Reply send(HttpRequest.Builder builder) throws Exception {
            HttpResponse<byte[]> response = http.send(builder.build(), HttpResponse.BodyHandlers.ofByteArray());
            for (String setCookie : response.headers().allValues("Set-Cookie")) {
                String pair = setCookie.split(";", 2)[0];
                int eq = pair.indexOf('=');
                if (eq <= 0) {
                    continue;
                }
                String name = pair.substring(0, eq).trim();
                String value = pair.substring(eq + 1).trim();
                if (value.isEmpty() || setCookie.toLowerCase().contains("max-age=0")) {
                    cookies.remove(name);
                } else {
                    cookies.put(name, value);
                }
            }
            return new Reply(response.statusCode(), response.body());
        }
    }
}
