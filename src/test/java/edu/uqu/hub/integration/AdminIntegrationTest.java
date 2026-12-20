package edu.uqu.hub.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.ResultActions;

class AdminIntegrationTest extends AbstractIntegrationTest {
    private long adminId;
    private MockHttpSession admin;

    @BeforeEach
    void createAndLoginAdmin() throws Exception {
        adminId = createUser("admin@uqu.edu.sa", "ADMIN", "ACTIVE");
        admin = login("admin@uqu.edu.sa");
    }

    private ResultActions createAccount(String name, String email, String password, String role) throws Exception {
        return mvc.perform(post("/api/admin/users").session(admin).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(json(Map.of("fullName", name, "email", email, "password", password, "role", role))));
    }

    private ResultActions setStatus(long userId, String value) throws Exception {
        return mvc.perform(patch("/api/admin/users/{id}/status", userId).param("value", value).session(admin).with(csrf()));
    }

    private String statusOf(String email) {
        return db.queryForObject("SELECT account_status FROM users WHERE university_email=?", String.class, email);
    }

    @Test
    void approvingAPendingMentorLetsThemSignIn() throws Exception {
        long mentorId = createUser("pending@uqu.edu.sa", "MENTOR", "PENDING");
        attemptLogin("pending@uqu.edu.sa", PASSWORD).andExpect(status().isUnauthorized());

        mvc.perform(get("/api/admin/mentors/pending").session(admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
        mvc.perform(patch("/api/admin/mentors/{id}/approve", mentorId).session(admin).with(csrf()))
                .andExpect(status().isOk());

        assertThat(statusOf("pending@uqu.edu.sa")).isEqualTo("ACTIVE");
        attemptLogin("pending@uqu.edu.sa", PASSWORD).andExpect(status().isOk());
    }

    @Test
    void approvingAnUnknownMentorFails() throws Exception {
        mvc.perform(patch("/api/admin/mentors/{id}/approve", 424242L).session(admin).with(csrf()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Mentor not found"));
    }

    @Test
    void suspendedAccountsCannotSignInUntilReactivated() throws Exception {
        long studentId = createUser("stu@uqu.edu.sa", "STUDENT", "ACTIVE");

        setStatus(studentId, "SUSPENDED").andExpect(status().isOk());
        attemptLogin("stu@uqu.edu.sa", PASSWORD).andExpect(status().isUnauthorized());

        setStatus(studentId, "ACTIVE").andExpect(status().isOk());
        attemptLogin("stu@uqu.edu.sa", PASSWORD).andExpect(status().isOk());
    }

    @Test
    void suspendingAnAccountEndsItsCurrentSession() throws Exception {
        long studentId = createUser("stu@uqu.edu.sa", "STUDENT", "ACTIVE");
        MockHttpSession student = login("stu@uqu.edu.sa");
        mvc.perform(get("/api/auth/me").session(student)).andExpect(status().isOk());

        setStatus(studentId, "SUSPENDED").andExpect(status().isOk());

        mvc.perform(get("/api/auth/me").session(student))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("Your account is no longer active"));
    }

    @Test
    void pendingMentorsAreActivatedOnlyByApproval() throws Exception {
        long mentorId = createUser("pending@uqu.edu.sa", "MENTOR", "PENDING");

        setStatus(mentorId, "ACTIVE").andExpect(status().isBadRequest());
        assertThat(statusOf("pending@uqu.edu.sa")).isEqualTo("PENDING");

        mvc.perform(patch("/api/admin/mentors/{id}/approve", mentorId).session(admin).with(csrf()))
                .andExpect(status().isOk());
        setStatus(mentorId, "SUSPENDED").andExpect(status().isOk());
        // approval cannot be used to reactivate a suspended mentor
        mvc.perform(patch("/api/admin/mentors/{id}/approve", mentorId).session(admin).with(csrf()))
                .andExpect(status().isBadRequest());
        assertThat(statusOf("pending@uqu.edu.sa")).isEqualTo("SUSPENDED");
    }

    @Test
    void statusChangeRejectsUnknownValuesAndProtectsAdmins() throws Exception {
        long studentId = createUser("stu@uqu.edu.sa", "STUDENT", "ACTIVE");
        setStatus(studentId, "PENDING").andExpect(status().isBadRequest());
        setStatus(adminId, "SUSPENDED").andExpect(status().isBadRequest());
        assertThat(statusOf("admin@uqu.edu.sa")).isEqualTo("ACTIVE");
    }

    @Test
    void adminCanCreateStudentAndMentorAccounts() throws Exception {
        createAccount("New Student", "newstudent@uqu.edu.sa", PASSWORD, "STUDENT").andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"));
        createAccount("New Mentor", "newmentor@uqu.edu.sa", PASSWORD, "MENTOR").andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PENDING"));

        assertThat(statusOf("newstudent@uqu.edu.sa")).isEqualTo("ACTIVE");
        assertThat(statusOf("newmentor@uqu.edu.sa")).isEqualTo("PENDING");
    }

    @Test
    void adminAccountCreationValidatesInput() throws Exception {
        createAccount("Bad", "bad@gmail.com", PASSWORD, "STUDENT").andExpect(status().isBadRequest());
        createAccount("Bad", "bad@uqu.edu.sa", "weakpassword", "STUDENT").andExpect(status().isBadRequest());
        createAccount("Bad", "bad@uqu.edu.sa", PASSWORD, "ADMIN").andExpect(status().isBadRequest());
        Integer count = db.queryForObject("SELECT COUNT(*) FROM users WHERE university_email=?", Integer.class, "bad@uqu.edu.sa");
        assertThat(count).isZero();
    }

    @Test
    void deletedAccountsAreHiddenAndCannotSignIn() throws Exception {
        long studentId = createUser("gone@uqu.edu.sa", "STUDENT", "ACTIVE");

        mvc.perform(delete("/api/admin/users/{id}", studentId).session(admin).with(csrf()))
                .andExpect(status().isOk());

        attemptLogin("gone@uqu.edu.sa", PASSWORD).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/admin/users").session(admin))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("gone@uqu.edu.sa"))));
        // soft delete: the row is kept for historical records
        Integer rows = db.queryForObject("SELECT COUNT(*) FROM users WHERE university_email=?", Integer.class, "gone@uqu.edu.sa");
        assertThat(rows).isEqualTo(1);
    }

    @Test
    void adminAccountsCannotBeDeleted() throws Exception {
        mvc.perform(delete("/api/admin/users/{id}", adminId).session(admin).with(csrf()))
                .andExpect(status().isBadRequest());
        assertThat(statusOf("admin@uqu.edu.sa")).isEqualTo("ACTIVE");
    }

    @Test
    void statisticsCountUsersAndPendingItems() throws Exception {
        createUser("p1@uqu.edu.sa", "MENTOR", "PENDING");
        createUser("s1@uqu.edu.sa", "STUDENT", "ACTIVE");
        mvc.perform(get("/api/admin/stats").session(admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.users").value(3))
                .andExpect(jsonPath("$.mentorsPending").value(1))
                .andExpect(jsonPath("$.bookings").value(0))
                .andExpect(jsonPath("$.resourcesPending").value(0));
    }
}
