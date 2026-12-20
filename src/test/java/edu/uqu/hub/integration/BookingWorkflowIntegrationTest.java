package edu.uqu.hub.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;

/**
 * Functional (system-level) tests of the core business flow: mentor profile -> availability -> search ->
 * booking -> decision -> completion -> rating, plus the invalid cases around it.
 */
class BookingWorkflowIntegrationTest extends AbstractIntegrationTest {
    private static final DateTimeFormatter ISO = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");

    // ---------- helpers ----------
    private static LocalDateTime inDays(int days, int hour) {
        return LocalDateTime.now().plusDays(days).withHour(hour).withMinute(0).withSecond(0).withNano(0);
    }

    private long activeMentorTeaching(String email, long courseId) {
        long id = createUser(email, "MENTOR", "ACTIVE");
        db.update("INSERT INTO mentor_courses(mentor_id,course_id) VALUES(?,?)", id, courseId);
        return id;
    }

    private long insertSlot(long mentorId, LocalDateTime start) {
        db.update("INSERT INTO availability_slots(mentor_id,starts_at,ends_at) VALUES(?,?,?)",
                mentorId, start, start.plusHours(1));
        Long id = db.queryForObject("SELECT MAX(id) FROM availability_slots", Long.class);
        return id;
    }

    private ResultActions addSlot(MockHttpSession mentor, LocalDateTime start, LocalDateTime end) throws Exception {
        return mvc.perform(post("/api/mentors/me/slots").session(mentor).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(json(Map.of("startsAt", start.format(ISO), "endsAt", end.format(ISO)))));
    }

    private ResultActions book(MockHttpSession student, long mentorId, long courseId, long slotId) throws Exception {
        return mvc.perform(post("/api/bookings").session(student).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(json(Map.of("mentorId", mentorId, "courseId", courseId, "slotId", slotId,
                        "topicNote", "Need help with linked lists"))));
    }

    private ResultActions decide(MockHttpSession mentor, long bookingId, String decision) throws Exception {
        // accepting must say where the session happens
        Map<String, String> body = "ACCEPTED".equals(decision)
                ? Map.of("decision", decision, "meetingMode", "IN_PERSON", "meetingPlace", "Library, study room 3")
                : Map.of("decision", decision);
        return sendDecision(mentor, bookingId, body);
    }

    private ResultActions sendDecision(MockHttpSession mentor, long bookingId, Map<String, String> body) throws Exception {
        return mvc.perform(patch("/api/bookings/{id}", bookingId).session(mentor).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(json(body)));
    }

    private ResultActions changeMeeting(MockHttpSession user, long bookingId, Map<String, String> body) throws Exception {
        return mvc.perform(patch("/api/bookings/{id}/meeting", bookingId).session(user).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(json(body)));
    }

    private ResultActions complete(MockHttpSession mentor, long bookingId) throws Exception {
        return mvc.perform(patch("/api/bookings/{id}/complete", bookingId).session(mentor).with(csrf()));
    }

    private ResultActions rate(MockHttpSession student, long bookingId, int score) throws Exception {
        return mvc.perform(post("/api/ratings").session(student).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(json(Map.of("bookingId", bookingId, "score", score, "comment", "Very helpful"))));
    }

    private long bookingOf(long studentId) {
        Long id = db.queryForObject("SELECT id FROM bookings WHERE student_id=?", Long.class, studentId);
        return id;
    }

    private String slotStatus(long slotId) {
        return db.queryForObject("SELECT slot_status FROM availability_slots WHERE id=?", String.class, slotId);
    }

    // ---------- the complete happy path ----------
    @Test
    void completeMentoringWorkflowFromProfileToRating() throws Exception {
        long cs = courseId("CS2105");
        long mentorId = createUser("mentor@uqu.edu.sa", "MENTOR", "ACTIVE");
        long studentId = createUser("student@uqu.edu.sa", "STUDENT", "ACTIVE");
        MockHttpSession mentor = login("mentor@uqu.edu.sa");
        MockHttpSession student = login("student@uqu.edu.sa");

        // 1. mentor completes the profile and publishes a slot
        mvc.perform(put("/api/mentors/me").session(mentor).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("bio", "Loves algorithms", "academicYear", 4, "courseIds", List.of(cs)))))
                .andExpect(status().isOk());
        addSlot(mentor, inDays(2, 10), inDays(2, 11)).andExpect(status().isOk());

        // 2. student finds the mentor by course and sees the free slot
        mvc.perform(get("/api/mentors").param("courseId", String.valueOf(cs)).session(student))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].courses").value("CS2105"));
        MvcResult slots = mvc.perform(get("/api/mentors/{id}/slots", mentorId).session(student))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andReturn();
        long slotId = idFrom(slots, "$[0].id");

        // 3. student requests the session: booking is PENDING, slot is locked, mentor is notified
        book(student, mentorId, cs, slotId).andExpect(status().isOk());
        long bookingId = bookingOf(studentId);
        assertThat(slotStatus(slotId)).isEqualTo("BOOKED");
        mvc.perform(get("/api/notifications").session(mentor))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        // 4. a second student cannot take the same slot
        createUser("student2@uqu.edu.sa", "STUDENT", "ACTIVE");
        MockHttpSession student2 = login("student2@uqu.edu.sa");
        book(student2, mentorId, cs, slotId)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("This slot is no longer available"));

        // 5. mentor accepts, then completes the session
        decide(mentor, bookingId, "ACCEPTED").andExpect(status().isOk());
        complete(mentor, bookingId).andExpect(status().isOk());
        mvc.perform(get("/api/bookings").session(student))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].booking_status").value("COMPLETED"));

        // 6. student rates the completed session once; a second rating is refused
        rate(student, bookingId, 5).andExpect(status().isOk());
        rate(student, bookingId, 4)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("You have already rated this session"));

        // 7. the rating shows up in mentor search
        String body = mvc.perform(get("/api/mentors").session(student))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        Number average = JsonPath.read(body, "$[0].average_rating");
        Number sessions = JsonPath.read(body, "$[0].completed_sessions");
        assertThat(average.doubleValue()).isEqualTo(5.0);
        assertThat(sessions.intValue()).isEqualTo(1);
    }

    // ---------- booking life-cycle variations ----------
    @Test
    void rejectingARequestFreesTheSlotAgain() throws Exception {
        long cs = courseId("CS2105");
        long mentorId = activeMentorTeaching("mentor@uqu.edu.sa", cs);
        long studentId = createUser("student@uqu.edu.sa", "STUDENT", "ACTIVE");
        long slotId = insertSlot(mentorId, inDays(2, 9));
        MockHttpSession mentor = login("mentor@uqu.edu.sa");
        MockHttpSession student = login("student@uqu.edu.sa");

        book(student, mentorId, cs, slotId).andExpect(status().isOk());
        decide(mentor, bookingOf(studentId), "REJECTED").andExpect(status().isOk());

        assertThat(slotStatus(slotId)).isEqualTo("AVAILABLE");
    }

    @Test
    void studentCancellationFreesTheSlotAndNotifiesTheMentor() throws Exception {
        long cs = courseId("CS2105");
        long mentorId = activeMentorTeaching("mentor@uqu.edu.sa", cs);
        long studentId = createUser("student@uqu.edu.sa", "STUDENT", "ACTIVE");
        long slotId = insertSlot(mentorId, inDays(2, 9));
        MockHttpSession mentor = login("mentor@uqu.edu.sa");
        MockHttpSession student = login("student@uqu.edu.sa");

        book(student, mentorId, cs, slotId).andExpect(status().isOk());
        long bookingId = bookingOf(studentId);
        mvc.perform(patch("/api/bookings/{id}/cancel", bookingId).session(student).with(csrf()))
                .andExpect(status().isOk());

        assertThat(slotStatus(slotId)).isEqualTo("AVAILABLE");
        mvc.perform(get("/api/notifications").session(mentor))
                .andExpect(jsonPath("$.length()").value(2));   // new request + cancellation
        // a cancelled booking cannot be cancelled again
        mvc.perform(patch("/api/bookings/{id}/cancel", bookingId).session(student).with(csrf()))
                .andExpect(status().isBadRequest());
    }

    @Test
    void onlyPendingRequestsCanBeDecided() throws Exception {
        long cs = courseId("CS2105");
        long mentorId = activeMentorTeaching("mentor@uqu.edu.sa", cs);
        long studentId = createUser("student@uqu.edu.sa", "STUDENT", "ACTIVE");
        long slotId = insertSlot(mentorId, inDays(2, 9));
        MockHttpSession mentor = login("mentor@uqu.edu.sa");
        MockHttpSession student = login("student@uqu.edu.sa");

        book(student, mentorId, cs, slotId).andExpect(status().isOk());
        long bookingId = bookingOf(studentId);
        decide(mentor, bookingId, "ACCEPTED").andExpect(status().isOk());
        decide(mentor, bookingId, "REJECTED")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Only pending requests can be decided"));
    }

    @Test
    void unknownDecisionValueIsRejected() throws Exception {
        long cs = courseId("CS2105");
        long mentorId = activeMentorTeaching("mentor@uqu.edu.sa", cs);
        long studentId = createUser("student@uqu.edu.sa", "STUDENT", "ACTIVE");
        long slotId = insertSlot(mentorId, inDays(2, 9));
        MockHttpSession mentor = login("mentor@uqu.edu.sa");
        MockHttpSession student = login("student@uqu.edu.sa");

        book(student, mentorId, cs, slotId).andExpect(status().isOk());
        decide(mentor, bookingOf(studentId), "MAYBE").andExpect(status().isBadRequest());
    }

    @Test
    void aMentorCannotDecideAnotherMentorsBooking() throws Exception {
        long cs = courseId("CS2105");
        long mentorId = activeMentorTeaching("mentor1@uqu.edu.sa", cs);
        activeMentorTeaching("mentor2@uqu.edu.sa", cs);
        long studentId = createUser("student@uqu.edu.sa", "STUDENT", "ACTIVE");
        long slotId = insertSlot(mentorId, inDays(2, 9));
        MockHttpSession otherMentor = login("mentor2@uqu.edu.sa");
        MockHttpSession student = login("student@uqu.edu.sa");

        book(student, mentorId, cs, slotId).andExpect(status().isOk());
        decide(otherMentor, bookingOf(studentId), "ACCEPTED")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Booking not found"));
    }

    // ---------- the admin follows every booking but does not act on them ----------
    @Test
    void adminSeesEveryBookingButCannotDecideThem() throws Exception {
        long cs = courseId("CS2105");
        long mentorId = activeMentorTeaching("mentor@uqu.edu.sa", cs);
        long firstId = createUser("first@uqu.edu.sa", "STUDENT", "ACTIVE");
        createUser("second@uqu.edu.sa", "STUDENT", "ACTIVE");
        createUser("admin@uqu.edu.sa", "ADMIN", "ACTIVE");
        long slot1 = insertSlot(mentorId, inDays(2, 9));
        long slot2 = insertSlot(mentorId, inDays(3, 9));
        MockHttpSession first = login("first@uqu.edu.sa");
        MockHttpSession second = login("second@uqu.edu.sa");
        MockHttpSession admin = login("admin@uqu.edu.sa");
        book(first, mentorId, cs, slot1).andExpect(status().isOk());
        book(second, mentorId, cs, slot2).andExpect(status().isOk());

        // each student still sees only their own booking; the admin sees both, with both names
        mvc.perform(get("/api/bookings").session(first)).andExpect(jsonPath("$.length()").value(1));
        mvc.perform(get("/api/bookings").session(admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].mentor_name").exists())
                .andExpect(jsonPath("$[0].student_name").exists());

        // deciding stays with the mentor
        sendDecision(admin, bookingOf(firstId), Map.of("decision", "REJECTED"))
                .andExpect(status().isForbidden());
    }

    // ---------- ratings: the mentor sees them and everyone signed in can read them ----------
    @Test
    void ratingsReachTheMentorAndEveryoneCanReadThem() throws Exception {
        long cs = courseId("CS2105");
        long mentorId = activeMentorTeaching("mentor@uqu.edu.sa", cs);
        long studentId = createUser("student@uqu.edu.sa", "STUDENT", "ACTIVE");
        createUser("other@uqu.edu.sa", "STUDENT", "ACTIVE");
        long slotId = insertSlot(mentorId, inDays(2, 9));
        MockHttpSession mentor = login("mentor@uqu.edu.sa");
        MockHttpSession student = login("student@uqu.edu.sa");
        MockHttpSession other = login("other@uqu.edu.sa");
        book(student, mentorId, cs, slotId).andExpect(status().isOk());
        long bookingId = bookingOf(studentId);
        decide(mentor, bookingId, "ACCEPTED").andExpect(status().isOk());
        complete(mentor, bookingId).andExpect(status().isOk());
        rate(student, bookingId, 5).andExpect(status().isOk());

        // the mentor is told, and sees the score and the comment on the session
        assertThat(db.queryForObject(
                "SELECT COUNT(*) FROM notifications WHERE recipient_id=? AND message=?", Integer.class,
                mentorId, "A student rated your session")).isEqualTo(1);
        mvc.perform(get("/api/bookings").session(mentor))
                .andExpect(jsonPath("$[0].rating_score").value(5))
                .andExpect(jsonPath("$[0].rating_comment").value("Very helpful"));
        // the student sees the rating they gave
        mvc.perform(get("/api/bookings").session(student))
                .andExpect(jsonPath("$[0].rating_score").value(5));

        // any signed-in user can read the mentor's reviews; the student's name is not part of them
        mvc.perform(get("/api/mentors/{id}/reviews", mentorId).session(other))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].score").value(5))
                .andExpect(jsonPath("$[0].comment").value("Very helpful"))
                .andExpect(jsonPath("$[0].course_code").value("CS2105"))
                .andExpect(jsonPath("$[0].student_id").doesNotExist())
                .andExpect(jsonPath("$[0].full_name").doesNotExist());
        mvc.perform(get("/api/mentors/{id}/reviews", mentorId).session(mentor))
                .andExpect(jsonPath("$.length()").value(1));
        mvc.perform(get("/api/mentors"))
                .andExpect(jsonPath("$[0].rating_count").value(1));
        // guests have to sign in first
        mvc.perform(get("/api/mentors/{id}/reviews", mentorId))
                .andExpect(status().isUnauthorized());
    }

    // ---------- meeting details given when accepting ----------
    @Test
    void acceptingSaysWhereTheSessionHappensInPersonOrOnline() throws Exception {
        long cs = courseId("CS2105");
        long mentorId = activeMentorTeaching("mentor1@uqu.edu.sa", cs);
        activeMentorTeaching("mentor2@uqu.edu.sa", cs);
        long studentId = createUser("student@uqu.edu.sa", "STUDENT", "ACTIVE");
        long slotId = insertSlot(mentorId, inDays(2, 9));
        MockHttpSession mentor = login("mentor1@uqu.edu.sa");
        MockHttpSession otherMentor = login("mentor2@uqu.edu.sa");
        MockHttpSession student = login("student@uqu.edu.sa");
        book(student, mentorId, cs, slotId).andExpect(status().isOk());
        long bookingId = bookingOf(studentId);

        // incomplete or unsafe meeting details are refused and the request stays pending
        sendDecision(mentor, bookingId, Map.of("decision", "ACCEPTED"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Choose whether the session is in person or online"));
        sendDecision(mentor, bookingId, Map.of("decision", "ACCEPTED", "meetingMode", "IN_PERSON"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Write where the session will take place"));
        for (String link : List.of("https://evil.example.com/zoom.us", "http://zoom.us/j/123", "https://notzoom.us/j/1", "zoom")) {
            sendDecision(mentor, bookingId, Map.of("decision", "ACCEPTED", "meetingMode", "ONLINE", "meetingLink", link))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.error").value("Add a Discord, Microsoft Teams or Zoom link"));
        }
        assertThat(db.queryForObject("SELECT booking_status FROM bookings WHERE id=?", String.class, bookingId))
                .isEqualTo("PENDING");

        // an online session with a Zoom link and a note: the student sees all of it
        sendDecision(mentor, bookingId, Map.of("decision", "ACCEPTED", "meetingMode", "ONLINE",
                        "meetingLink", "https://us02web.zoom.us/j/123456789", "mentorNote", "Bring your lab sheet"))
                .andExpect(status().isOk());
        mvc.perform(get("/api/bookings").session(student))
                .andExpect(jsonPath("$[0].booking_status").value("ACCEPTED"))
                .andExpect(jsonPath("$[0].meeting_mode").value("ONLINE"))
                .andExpect(jsonPath("$[0].meeting_link").value("https://us02web.zoom.us/j/123456789"))
                .andExpect(jsonPath("$[0].mentor_note").value("Bring your lab sheet"));

        // the mentor moves it to an in-person room; the old link is cleared and the student is notified
        changeMeeting(mentor, bookingId, Map.of("meetingMode", "IN_PERSON", "meetingPlace", "Building 3, room 12"))
                .andExpect(status().isOk());
        mvc.perform(get("/api/bookings").session(student))
                .andExpect(jsonPath("$[0].meeting_mode").value("IN_PERSON"))
                .andExpect(jsonPath("$[0].meeting_place").value("Building 3, room 12"))
                .andExpect(jsonPath("$[0].meeting_link").doesNotExist());
        assertThat(db.queryForObject(
                "SELECT COUNT(*) FROM notifications WHERE recipient_id=? AND message=?", Integer.class,
                studentId, "The meeting details of your session were updated")).isEqualTo(1);

        // only the booking's own mentor can change it
        changeMeeting(student, bookingId, Map.of("meetingMode", "IN_PERSON", "meetingPlace", "Cafe"))
                .andExpect(status().isForbidden());
        changeMeeting(otherMentor, bookingId, Map.of("meetingMode", "IN_PERSON", "meetingPlace", "Cafe"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Accepted booking not found"));
    }

    // ---------- invalid booking requests ----------
    @Test
    void cannotBookACourseTheMentorDoesNotTeach() throws Exception {
        long mentorId = activeMentorTeaching("mentor@uqu.edu.sa", courseId("CS2105"));
        createUser("student@uqu.edu.sa", "STUDENT", "ACTIVE");
        long slotId = insertSlot(mentorId, inDays(2, 9));
        MockHttpSession student = login("student@uqu.edu.sa");

        book(student, mentorId, courseId("DS2201"), slotId)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Mentor does not teach this course"));
    }

    @Test
    void cannotBookAnUnknownSlot() throws Exception {
        long cs = courseId("CS2105");
        long mentorId = activeMentorTeaching("mentor@uqu.edu.sa", cs);
        createUser("student@uqu.edu.sa", "STUDENT", "ACTIVE");
        MockHttpSession student = login("student@uqu.edu.sa");

        book(student, mentorId, cs, 999999L)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Availability slot not found"));
    }

    @Test
    void cannotBookASlotThatAlreadyStarted() throws Exception {
        long cs = courseId("CS2105");
        long mentorId = activeMentorTeaching("mentor@uqu.edu.sa", cs);
        createUser("student@uqu.edu.sa", "STUDENT", "ACTIVE");
        long pastSlot = insertSlot(mentorId, LocalDateTime.now().minusDays(1));
        MockHttpSession student = login("student@uqu.edu.sa");

        book(student, mentorId, cs, pastSlot).andExpect(status().isBadRequest());
        assertThat(slotStatus(pastSlot)).isEqualTo("AVAILABLE");
    }

    @Test
    void aStudentCannotHoldTwoSessionsAtTheSameTime() throws Exception {
        long cs = courseId("CS2105");
        long mentor1 = activeMentorTeaching("mentor1@uqu.edu.sa", cs);
        long mentor2 = activeMentorTeaching("mentor2@uqu.edu.sa", cs);
        createUser("student@uqu.edu.sa", "STUDENT", "ACTIVE");
        long first = insertSlot(mentor1, inDays(2, 9));
        long sameTime = insertSlot(mentor2, inDays(2, 9));
        long later = insertSlot(mentor2, inDays(2, 11));
        MockHttpSession student = login("student@uqu.edu.sa");

        book(student, mentor1, cs, first).andExpect(status().isOk());
        book(student, mentor2, cs, sameTime)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("You already have a session at this time"));
        assertThat(slotStatus(sameTime)).isEqualTo("AVAILABLE");
        book(student, mentor2, cs, later).andExpect(status().isOk());
    }

    @Test
    void cannotBookWithSuspendedMentor() throws Exception {
        long cs = courseId("CS2105");
        long mentorId = activeMentorTeaching("mentor@uqu.edu.sa", cs);
        createUser("student@uqu.edu.sa", "STUDENT", "ACTIVE");
        long slotId = insertSlot(mentorId, inDays(2, 9));
        MockHttpSession student = login("student@uqu.edu.sa");
        db.update("UPDATE users SET account_status='SUSPENDED' WHERE id=?", mentorId);

        book(student, mentorId, cs, slotId).andExpect(status().isBadRequest());
    }

    @Test
    void pendingMentorsAreNotListedInSearch() throws Exception {
        long mentorId = createUser("pending@uqu.edu.sa", "MENTOR", "PENDING");
        db.update("INSERT INTO mentor_courses(mentor_id,course_id) VALUES(?,?)", mentorId, courseId("CS2105"));
        mvc.perform(get("/api/mentors")).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
    }

    // ---------- availability rules ----------
    @Test
    void mentorCannotAddASlotInThePastOrEndingBeforeItStarts() throws Exception {
        createUser("mentor@uqu.edu.sa", "MENTOR", "ACTIVE");
        MockHttpSession mentor = login("mentor@uqu.edu.sa");

        addSlot(mentor, LocalDateTime.now().minusHours(3), LocalDateTime.now().minusHours(2))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Choose a future time range"));
        addSlot(mentor, inDays(2, 12), inDays(2, 11)).andExpect(status().isBadRequest());
    }

    @Test
    void overlappingSlotsAreRejected() throws Exception {
        createUser("mentor@uqu.edu.sa", "MENTOR", "ACTIVE");
        MockHttpSession mentor = login("mentor@uqu.edu.sa");

        addSlot(mentor, inDays(2, 10), inDays(2, 12)).andExpect(status().isOk());
        addSlot(mentor, inDays(2, 11), inDays(2, 13))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("This time overlaps an existing slot"));
        addSlot(mentor, inDays(2, 12), inDays(2, 13)).andExpect(status().isOk());   // back-to-back is fine
    }

    @Test
    void aBookedSlotCannotBeRemoved() throws Exception {
        long cs = courseId("CS2105");
        long mentorId = activeMentorTeaching("mentor@uqu.edu.sa", cs);
        createUser("student@uqu.edu.sa", "STUDENT", "ACTIVE");
        long slotId = insertSlot(mentorId, inDays(2, 9));
        MockHttpSession mentor = login("mentor@uqu.edu.sa");
        MockHttpSession student = login("student@uqu.edu.sa");

        book(student, mentorId, cs, slotId).andExpect(status().isOk());
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .delete("/api/mentors/me/slots/{id}", slotId).session(mentor).with(csrf()))
                .andExpect(status().isBadRequest());
    }

    @Test
    void mentorProfileWithAnUnknownCourseIsRejectedNotACrash() throws Exception {
        createUser("mentor@uqu.edu.sa", "MENTOR", "ACTIVE");
        MockHttpSession mentor = login("mentor@uqu.edu.sa");

        mvc.perform(put("/api/mentors/me").session(mentor).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("bio", "x", "academicYear", 2, "courseIds", List.of(987654L)))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").exists());
    }

    // ---------- rating rules ----------
    @Test
    void cannotRateASessionThatIsNotCompleted() throws Exception {
        long cs = courseId("CS2105");
        long mentorId = activeMentorTeaching("mentor@uqu.edu.sa", cs);
        long studentId = createUser("student@uqu.edu.sa", "STUDENT", "ACTIVE");
        long slotId = insertSlot(mentorId, inDays(2, 9));
        MockHttpSession student = login("student@uqu.edu.sa");

        book(student, mentorId, cs, slotId).andExpect(status().isOk());
        rate(student, bookingOf(studentId), 5)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Only your completed sessions can be rated"));
    }

    @Test
    void cannotRateAnotherStudentsSession() throws Exception {
        long cs = courseId("CS2105");
        long mentorId = activeMentorTeaching("mentor@uqu.edu.sa", cs);
        long studentId = createUser("student@uqu.edu.sa", "STUDENT", "ACTIVE");
        createUser("other@uqu.edu.sa", "STUDENT", "ACTIVE");
        long slotId = insertSlot(mentorId, inDays(2, 9));
        MockHttpSession mentor = login("mentor@uqu.edu.sa");
        MockHttpSession student = login("student@uqu.edu.sa");
        MockHttpSession other = login("other@uqu.edu.sa");

        book(student, mentorId, cs, slotId).andExpect(status().isOk());
        long bookingId = bookingOf(studentId);
        decide(mentor, bookingId, "ACCEPTED").andExpect(status().isOk());
        complete(mentor, bookingId).andExpect(status().isOk());

        rate(other, bookingId, 1).andExpect(status().isBadRequest());
    }

    @Test
    void ratingScoreOutsideOneToFiveIsRejected() throws Exception {
        createUser("student@uqu.edu.sa", "STUDENT", "ACTIVE");
        MockHttpSession student = login("student@uqu.edu.sa");

        rate(student, 1L, 9)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.score").exists());
    }
}
