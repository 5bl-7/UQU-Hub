package edu.uqu.hub.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.ResultActions;

class AuthIntegrationTest extends AbstractIntegrationTest {

    private ResultActions register(String name, String email, String password, String role) throws Exception {
        return mvc.perform(post("/api/auth/register").with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(json(Map.of("fullName", name, "email", email, "password", password, "role", role))));
    }

    private int userCount() {
        Integer n = db.queryForObject("SELECT COUNT(*) FROM users", Integer.class);
        return n;
    }

    @Test
    void studentRegistrationStoresOnlyABcryptHash() throws Exception {
        register("Ali Student", "ali@uqu.edu.sa", PASSWORD, "STUDENT").andExpect(status().isOk());

        Map<String, Object> row = db.queryForMap(
                "SELECT role, account_status, password_hash FROM users WHERE university_email=?", "ali@uqu.edu.sa");
        assertThat(row.get("role")).isEqualTo("STUDENT");
        assertThat(row.get("account_status")).isEqualTo("ACTIVE");
        assertThat((String) row.get("password_hash")).startsWith("$2").isNotEqualTo(PASSWORD);
    }

    @Test
    void studentEmailDomainIsAccepted() throws Exception {
        register("Sara Student", "s44123456@st.uqu.edu.sa", PASSWORD, "STUDENT").andExpect(status().isOk());
    }

    @Test
    void registrationRejectsNonUniversityEmail() throws Exception {
        register("Ali", "ali@gmail.com", PASSWORD, "STUDENT")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").exists());
        assertThat(userCount()).isZero();
    }

    @Test
    void registrationRejectsWeakPassword() throws Exception {
        register("Ali", "ali@uqu.edu.sa", "password", "STUDENT")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.password").exists());
        assertThat(userCount()).isZero();
    }

    @Test
    void nobodyCanSelfRegisterAsAdmin() throws Exception {
        register("Mallory", "mallory@uqu.edu.sa", PASSWORD, "ADMIN").andExpect(status().isBadRequest());
        assertThat(userCount()).isZero();
    }

    @Test
    void duplicateEmailIsRejectedWithConflict() throws Exception {
        register("Ali", "dup@uqu.edu.sa", PASSWORD, "STUDENT").andExpect(status().isOk());
        register("Ali Again", "dup@uqu.edu.sa", PASSWORD, "STUDENT").andExpect(status().isConflict());
        assertThat(userCount()).isEqualTo(1);
    }

    @Test
    void mentorRegistrationStartsPendingAndCannotSignInYet() throws Exception {
        register("Mona Mentor", "mona@uqu.edu.sa", PASSWORD, "MENTOR").andExpect(status().isOk());
        assertThat(db.queryForObject("SELECT account_status FROM users WHERE university_email=?", String.class,
                "mona@uqu.edu.sa")).isEqualTo("PENDING");
        attemptLogin("mona@uqu.edu.sa", PASSWORD).andExpect(status().isUnauthorized());
    }

    @Test
    void loginReturnsTheProfileAndTheSessionGivesAccess() throws Exception {
        createUser("stu@uqu.edu.sa", "STUDENT", "ACTIVE");
        MockHttpSession session = login("stu@uqu.edu.sa");

        mvc.perform(get("/api/auth/me").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.university_email").value("stu@uqu.edu.sa"))
                .andExpect(jsonPath("$.role").value("STUDENT"));
    }

    @Test
    void loginIsCaseInsensitiveForTheEmail() throws Exception {
        createUser("case@uqu.edu.sa", "STUDENT", "ACTIVE");
        attemptLogin("CASE@UQU.edu.sa", PASSWORD).andExpect(status().isOk());
    }

    @Test
    void wrongPasswordAndUnknownUserGetTheSameAnswer() throws Exception {
        createUser("known@uqu.edu.sa", "STUDENT", "ACTIVE");
        String wrongPassword = attemptLogin("known@uqu.edu.sa", "Wrong-Passw0rd")
                .andExpect(status().isUnauthorized()).andReturn().getResponse().getContentAsString();
        String unknownUser = attemptLogin("nobody@uqu.edu.sa", "Wrong-Passw0rd")
                .andExpect(status().isUnauthorized()).andReturn().getResponse().getContentAsString();
        assertThat(wrongPassword).isEqualTo(unknownUser);
    }

    @Test
    void protectedEndpointsNeedAuthentication() throws Exception {
        mvc.perform(get("/api/bookings"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").exists());
        mvc.perform(get("/api/auth/me")).andExpect(status().isUnauthorized());
    }

    @Test
    void repeatedFailedLoginsLockTheAccountTemporarily() throws Exception {
        createUser("locked@uqu.edu.sa", "STUDENT", "ACTIVE");
        for (int i = 0; i < 5; i++) {
            attemptLogin("locked@uqu.edu.sa", "Wrong-Passw0rd").andExpect(status().isUnauthorized());
        }
        // even the correct password is refused while the account is locked
        attemptLogin("locked@uqu.edu.sa", PASSWORD).andExpect(status().isTooManyRequests());
    }

    @Test
    void postWithoutCsrfTokenIsRejected() throws Exception {
        mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", "a@uqu.edu.sa", "password", PASSWORD))))
                .andExpect(status().isForbidden());
    }

    @Test
    void malformedJsonGetsAJsonErrorNotAStackTrace() throws Exception {
        mvc.perform(post("/api/auth/register").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{not valid json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").exists());
    }

    @Test
    void logoutEndsTheSession() throws Exception {
        createUser("bye@uqu.edu.sa", "STUDENT", "ACTIVE");
        MockHttpSession session = login("bye@uqu.edu.sa");

        mvc.perform(post("/api/auth/logout").session(session).with(csrf())).andExpect(status().isNoContent());
        mvc.perform(get("/api/auth/me").session(session)).andExpect(status().isUnauthorized());
    }
}
