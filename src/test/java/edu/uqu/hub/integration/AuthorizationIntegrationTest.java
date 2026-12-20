package edu.uqu.hub.integration;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;

/** Role-based access control: the server must refuse actions the role does not allow, whatever the UI shows. */
class AuthorizationIntegrationTest extends AbstractIntegrationTest {

    @Test
    void studentsCannotUseMentorEndpoints() throws Exception {
        createUser("stu@uqu.edu.sa", "STUDENT", "ACTIVE");
        MockHttpSession student = login("stu@uqu.edu.sa");
        mvc.perform(get("/api/mentors/me").session(student)).andExpect(status().isForbidden());
        mvc.perform(get("/api/mentors/me/slots").session(student)).andExpect(status().isForbidden());
    }

    @Test
    void studentsAndMentorsCannotUseAdminEndpoints() throws Exception {
        createUser("stu@uqu.edu.sa", "STUDENT", "ACTIVE");
        createUser("men@uqu.edu.sa", "MENTOR", "ACTIVE");
        MockHttpSession student = login("stu@uqu.edu.sa");
        MockHttpSession mentor = login("men@uqu.edu.sa");
        mvc.perform(get("/api/admin/stats").session(student)).andExpect(status().isForbidden());
        mvc.perform(get("/api/admin/users").session(mentor)).andExpect(status().isForbidden());
    }

    @Test
    void anonymousUsersCannotUseAdminEndpoints() throws Exception {
        mvc.perform(get("/api/admin/stats")).andExpect(status().isUnauthorized());
    }

    @Test
    void mentorsCannotCreateBookings() throws Exception {
        createUser("men@uqu.edu.sa", "MENTOR", "ACTIVE");
        MockHttpSession mentor = login("men@uqu.edu.sa");
        mvc.perform(post("/api/bookings").session(mentor).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("mentorId", 1, "courseId", 1, "slotId", 1))))
                .andExpect(status().isForbidden());
    }

    @Test
    void studentsCannotUploadResources() throws Exception {
        createUser("stu@uqu.edu.sa", "STUDENT", "ACTIVE");
        MockHttpSession student = login("stu@uqu.edu.sa");
        upload(student, "notes.pdf", "application/pdf", pdfBytes(), courseId("CS2105"), "Notes")
                .andExpect(status().isForbidden());
        Integer count = db.queryForObject("SELECT COUNT(*) FROM resources", Integer.class);
        org.assertj.core.api.Assertions.assertThat(count).isZero();
    }

    @Test
    void adminsCanReadStatistics() throws Exception {
        createUser("admin@uqu.edu.sa", "ADMIN", "ACTIVE");
        MockHttpSession admin = login("admin@uqu.edu.sa");
        mvc.perform(get("/api/admin/stats").session(admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.users").value(1));
    }

    @Test
    void publicEndpointsWorkWithoutLogin() throws Exception {
        mvc.perform(get("/api/health")).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("UP"));
        mvc.perform(get("/api/courses")).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(30));
        mvc.perform(get("/api/resources")).andExpect(status().isOk());
        mvc.perform(get("/api/mentors")).andExpect(status().isOk());
    }

    @Test
    void availabilityAndDownloadsRequireLogin() throws Exception {
        mvc.perform(get("/api/mentors/1/slots")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/resources/1/download")).andExpect(status().isUnauthorized());
    }
}
