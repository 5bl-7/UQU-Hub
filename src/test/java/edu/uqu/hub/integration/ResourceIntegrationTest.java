package edu.uqu.hub.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.ResultActions;

/** Upload, validation and moderation of academic resources. */
class ResourceIntegrationTest extends AbstractIntegrationTest {

    private long onlyResourceId() {
        Long id = db.queryForObject("SELECT id FROM resources", Long.class);
        return id;
    }

    private String moderationStatus(long id) {
        return db.queryForObject("SELECT moderation_status FROM resources WHERE id=?", String.class, id);
    }

    private int resourceCount() {
        Integer n = db.queryForObject("SELECT COUNT(*) FROM resources", Integer.class);
        return n;
    }

    @Test
    void uploadStaysPendingUntilAnAdminApprovesIt() throws Exception {
        createUser("mentor@uqu.edu.sa", "MENTOR", "ACTIVE");
        createUser("admin@uqu.edu.sa", "ADMIN", "ACTIVE");
        createUser("student@uqu.edu.sa", "STUDENT", "ACTIVE");
        MockHttpSession mentor = login("mentor@uqu.edu.sa");
        MockHttpSession admin = login("admin@uqu.edu.sa");
        MockHttpSession student = login("student@uqu.edu.sa");

        upload(mentor, "trees.pdf", "application/pdf", pdfBytes(), courseId("CS2105"), "Tree notes")
                .andExpect(status().isOk());
        long id = onlyResourceId();
        assertThat(moderationStatus(id)).isEqualTo("PENDING");

        // not visible to the public and not downloadable while pending
        mvc.perform(get("/api/resources")).andExpect(jsonPath("$.length()").value(0));
        mvc.perform(get("/api/resources/{id}/download", id).session(student)).andExpect(status().isNotFound());
        mvc.perform(get("/api/resources/{id}/download", id).session(mentor)).andExpect(status().isNotFound());

        // the admin can open the pending file to check it before approving
        byte[] reviewed = mvc.perform(get("/api/resources/{id}/download", id).session(admin))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray();
        assertThat(reviewed).isEqualTo(pdfBytes());

        // admin approves -> listed and downloadable, byte for byte
        mvc.perform(patch("/api/admin/resources/{id}", id).param("status", "APPROVED").session(admin).with(csrf()))
                .andExpect(status().isOk());
        mvc.perform(get("/api/resources")).andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].title").value("Tree notes"));
        byte[] downloaded = mvc.perform(get("/api/resources/{id}/download", id).session(student))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.containsString("attachment")))
                .andReturn().getResponse().getContentAsByteArray();
        assertThat(downloaded).isEqualTo(pdfBytes());
    }

    @Test
    void approvedFilesCanBeReadInTheBrowserBeforeDownloading() throws Exception {
        createUser("mentor@uqu.edu.sa", "MENTOR", "ACTIVE");
        createUser("admin@uqu.edu.sa", "ADMIN", "ACTIVE");
        createUser("student@uqu.edu.sa", "STUDENT", "ACTIVE");
        MockHttpSession mentor = login("mentor@uqu.edu.sa");
        MockHttpSession admin = login("admin@uqu.edu.sa");
        MockHttpSession student = login("student@uqu.edu.sa");

        upload(mentor, "trees.pdf", "application/pdf", pdfBytes(), courseId("CS2105"), "Tree notes")
                .andExpect(status().isOk());
        long id = onlyResourceId();

        // pending: only the admin can open it, to review it
        mvc.perform(get("/api/resources/{id}/view", id).session(student)).andExpect(status().isNotFound());
        mvc.perform(get("/api/resources/{id}/view", id).session(admin))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.containsString("inline")));

        // approved: every signed-in user can read it in the browser
        mvc.perform(patch("/api/admin/resources/{id}", id).param("status", "APPROVED").session(admin).with(csrf()))
                .andExpect(status().isOk());
        byte[] shown = mvc.perform(get("/api/resources/{id}/view", id).session(student))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", org.hamcrest.Matchers.startsWith("application/pdf")))
                .andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.containsString("inline")))
                .andReturn().getResponse().getContentAsByteArray();
        assertThat(shown).isEqualTo(pdfBytes());
    }

    private ResultActions uploadWithType(MockHttpSession session, long courseId, String title, String category)
            throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "notes.pdf", "application/pdf", pdfBytes());
        return mvc.perform(multipart("/api/resources").file(file)
                .param("courseId", String.valueOf(courseId))
                .param("title", title)
                .param("category", category)
                .session(session)
                .with(csrf()));
    }

    @Test
    void resourcesHaveATypeAndCanBeFilteredByCourseAndType() throws Exception {
        createUser("mentor@uqu.edu.sa", "MENTOR", "ACTIVE");
        createUser("admin@uqu.edu.sa", "ADMIN", "ACTIVE");
        MockHttpSession mentor = login("mentor@uqu.edu.sa");
        MockHttpSession admin = login("admin@uqu.edu.sa");
        long dataStructures = courseId("CS2105");
        long databases = courseId("DS2201");

        uploadWithType(mentor, dataStructures, "Lecture 1", "LECTURE").andExpect(status().isOk());
        uploadWithType(mentor, dataStructures, "Lab 1", "lab").andExpect(status().isOk());   // case does not matter
        uploadWithType(mentor, databases, "Database summary", "SUMMARY").andExpect(status().isOk());
        upload(mentor, "old.pdf", "application/pdf", pdfBytes(), databases, "No type")   // no type -> OTHER
                .andExpect(status().isOk());
        uploadWithType(mentor, dataStructures, "Homework answers", "HOMEWORK")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Unknown resource type"));

        for (Long id : db.queryForList("SELECT id FROM resources", Long.class)) {
            mvc.perform(patch("/api/admin/resources/{id}", id).param("status", "APPROVED").session(admin).with(csrf()))
                    .andExpect(status().isOk());
        }

        mvc.perform(get("/api/resources")).andExpect(jsonPath("$.length()").value(4));
        mvc.perform(get("/api/resources").param("courseId", String.valueOf(dataStructures)))
                .andExpect(jsonPath("$.length()").value(2));
        mvc.perform(get("/api/resources").param("courseId", String.valueOf(dataStructures)).param("category", "LAB"))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].title").value("Lab 1"))
                .andExpect(jsonPath("$[0].category").value("LAB"));
        mvc.perform(get("/api/resources").param("category", "OTHER"))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].title").value("No type"));
        mvc.perform(get("/api/resources").param("category", "HOMEWORK")).andExpect(status().isBadRequest());
    }

    @Test
    void approveAllPublishesOnlyThePendingFilesTheAdminSaw() throws Exception {
        createUser("mentor@uqu.edu.sa", "MENTOR", "ACTIVE");
        createUser("admin@uqu.edu.sa", "ADMIN", "ACTIVE");
        MockHttpSession mentor = login("mentor@uqu.edu.sa");
        MockHttpSession admin = login("admin@uqu.edu.sa");
        long course = courseId("CS2105");

        uploadWithType(mentor, course, "Lecture 1", "LECTURE").andExpect(status().isOk());
        uploadWithType(mentor, course, "Lab 1", "LAB").andExpect(status().isOk());
        List<Long> onScreen = db.queryForList("SELECT id FROM resources ORDER BY id", Long.class);
        // uploaded after the admin opened the page: must stay pending
        uploadWithType(mentor, course, "Late summary", "SUMMARY").andExpect(status().isOk());

        approveAll(admin, "{\"ids\":[" + onScreen.get(0) + "," + onScreen.get(1) + "]}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.approved").value(2));
        assertThat(moderationStatus(onScreen.get(0))).isEqualTo("APPROVED");
        assertThat(moderationStatus(onScreen.get(1))).isEqualTo("APPROVED");
        mvc.perform(get("/api/resources")).andExpect(jsonPath("$.length()").value(2));
        mvc.perform(get("/api/admin/resources/pending").session(admin))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].title").value("Late summary"));

        // an empty list is refused, and only admins may approve
        approveAll(admin, "{\"ids\":[]}").andExpect(status().isBadRequest());
        approveAll(mentor, "{\"ids\":[" + onScreen.get(0) + "]}").andExpect(status().isForbidden());
    }

    private ResultActions approveAll(MockHttpSession session, String json) throws Exception {
        return mvc.perform(patch("/api/admin/resources/approve-all")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json)
                .session(session)
                .with(csrf()));
    }

    @Test
    void removedResourcesDisappearAgain() throws Exception {
        createUser("mentor@uqu.edu.sa", "MENTOR", "ACTIVE");
        createUser("admin@uqu.edu.sa", "ADMIN", "ACTIVE");
        MockHttpSession mentor = login("mentor@uqu.edu.sa");
        MockHttpSession admin = login("admin@uqu.edu.sa");

        upload(mentor, "trees.pdf", "application/pdf", pdfBytes(), courseId("CS2105"), "Tree notes")
                .andExpect(status().isOk());
        long id = onlyResourceId();
        mvc.perform(patch("/api/admin/resources/{id}", id).param("status", "APPROVED").session(admin).with(csrf()))
                .andExpect(status().isOk());
        mvc.perform(patch("/api/admin/resources/{id}", id).param("status", "REMOVED").session(admin).with(csrf()))
                .andExpect(status().isOk());

        mvc.perform(get("/api/resources")).andExpect(jsonPath("$.length()").value(0));
        mvc.perform(get("/api/resources/{id}/download", id).session(admin)).andExpect(status().isNotFound());
    }

    @Test
    void moderationRejectsUnknownStatusAndUnknownResource() throws Exception {
        createUser("admin@uqu.edu.sa", "ADMIN", "ACTIVE");
        MockHttpSession admin = login("admin@uqu.edu.sa");

        mvc.perform(patch("/api/admin/resources/{id}", 1L).param("status", "DELETED").session(admin).with(csrf()))
                .andExpect(status().isBadRequest());
        mvc.perform(patch("/api/admin/resources/{id}", 424242L).param("status", "APPROVED").session(admin).with(csrf()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Resource not found"));
    }

    @Test
    void uploadRejectsDisallowedFileTypes() throws Exception {
        createUser("mentor@uqu.edu.sa", "MENTOR", "ACTIVE");
        MockHttpSession mentor = login("mentor@uqu.edu.sa");

        upload(mentor, "run.exe", "application/octet-stream", "MZ".getBytes(StandardCharsets.US_ASCII),
                courseId("CS2105"), "Program")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("File type is not allowed"));
        assertThat(resourceCount()).isZero();
    }

    @Test
    void uploadRejectsAFileWhoseContentDoesNotMatchItsExtension() throws Exception {
        createUser("mentor@uqu.edu.sa", "MENTOR", "ACTIVE");
        MockHttpSession mentor = login("mentor@uqu.edu.sa");

        upload(mentor, "fake.pdf", "application/pdf", "MZ this is really an executable".getBytes(StandardCharsets.US_ASCII),
                courseId("CS2105"), "Fake")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("File content does not match its extension"));
        assertThat(resourceCount()).isZero();
    }

    @Test
    void uploadRejectsAFileOverTenMegabytes() throws Exception {
        createUser("mentor@uqu.edu.sa", "MENTOR", "ACTIVE");
        MockHttpSession mentor = login("mentor@uqu.edu.sa");

        upload(mentor, "big.pdf", "application/pdf", new byte[10 * 1024 * 1024 + 1], courseId("CS2105"), "Big")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("File must be between 1 byte and 10 MB"));
        assertThat(resourceCount()).isZero();
    }

    @Test
    void uploadRejectsEmptyFilesBlankTitlesAndUnknownCourses() throws Exception {
        createUser("mentor@uqu.edu.sa", "MENTOR", "ACTIVE");
        MockHttpSession mentor = login("mentor@uqu.edu.sa");

        upload(mentor, "empty.pdf", "application/pdf", new byte[0], courseId("CS2105"), "Empty")
                .andExpect(status().isBadRequest());
        upload(mentor, "notes.pdf", "application/pdf", pdfBytes(), courseId("CS2105"), "   ")
                .andExpect(status().isBadRequest());
        upload(mentor, "notes.pdf", "application/pdf", pdfBytes(), 987654L, "Notes")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Course not found"));
        assertThat(resourceCount()).isZero();
    }
}
