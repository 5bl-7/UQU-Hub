package edu.uqu.hub.api;

import static org.assertj.core.api.Assertions.assertThat;

import edu.uqu.hub.admin.AdminController;
import edu.uqu.hub.booking.BookingController;
import edu.uqu.hub.mentor.MentorController;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Input-validation tests: the Jakarta constraints on every request body, checked without starting the server. */
class InputValidationTest {
    private static ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll
    static void setUp() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void tearDown() {
        factory.close();
    }

    private static Set<String> invalidFields(Object bean) {
        return validator.validate(bean).stream()
                .map(ConstraintViolation::getPropertyPath)
                .map(Object::toString)
                .collect(Collectors.toSet());
    }

    // ---- registration ----
    @Test
    void validRegistrationHasNoViolations() {
        assertThat(invalidFields(new AuthController.Register("Ali Test", "ali@uqu.edu.sa", "Passw0rd!", "STUDENT"))).isEmpty();
    }

    @Test
    void registrationRejectsBadEmailBlankNameAndBlankRole() {
        Set<String> fields = invalidFields(new AuthController.Register(" ", "not-an-email", "Passw0rd!", ""));
        assertThat(fields).contains("fullName", "email", "role");
    }

    @Test
    void passwordMustBeLongEnoughAndContainLetterAndDigit() {
        assertThat(invalidFields(new AuthController.Register("Ali", "a@uqu.edu.sa", "Ab1", "STUDENT"))).contains("password");
        assertThat(invalidFields(new AuthController.Register("Ali", "a@uqu.edu.sa", "onlyletters", "STUDENT"))).contains("password");
        assertThat(invalidFields(new AuthController.Register("Ali", "a@uqu.edu.sa", "12345678", "STUDENT"))).contains("password");
        assertThat(invalidFields(new AuthController.Register("Ali", "a@uqu.edu.sa", "a".repeat(70) + "12345", "STUDENT"))).contains("password");
    }

    @Test
    void nameLengthIsLimited() {
        assertThat(invalidFields(new AuthController.Register("x".repeat(121), "a@uqu.edu.sa", "Passw0rd!", "STUDENT"))).contains("fullName");
    }

    @Test
    void loginRequiresEmailAndPassword() {
        assertThat(invalidFields(new AuthController.Login("", ""))).contains("email", "password");
    }

    @Test
    void adminCreatedAccountsFollowTheSamePasswordRule() {
        assertThat(invalidFields(new AdminController.CreateUser("Sara", "s@uqu.edu.sa", "nodigitshere", "STUDENT"))).contains("password");
        assertThat(invalidFields(new AdminController.CreateUser("Sara", "s@uqu.edu.sa", "Passw0rd!", "STUDENT"))).isEmpty();
    }

    // ---- bookings ----
    @Test
    void bookingIdsMustBePositiveAndNoteIsLimited() {
        assertThat(invalidFields(new BookingController.Request(1, 1, 1, "help with trees"))).isEmpty();
        assertThat(invalidFields(new BookingController.Request(0, -1, 0, null))).contains("mentorId", "courseId", "slotId");
        assertThat(invalidFields(new BookingController.Request(1, 1, 1, "n".repeat(1001)))).contains("topicNote");
    }

    @Test
    void decisionCannotBeBlank() {
        assertThat(invalidFields(new BookingController.Decision("", null, null, null, null))).contains("decision");
    }

    // ---- ratings ----
    @Test
    void ratingScoreMustBeBetweenOneAndFive() {
        assertThat(invalidFields(new RatingController.Review(1, 0, null))).contains("score");
        assertThat(invalidFields(new RatingController.Review(1, 6, null))).contains("score");
        assertThat(invalidFields(new RatingController.Review(1, 1, null))).isEmpty();
        assertThat(invalidFields(new RatingController.Review(1, 5, "great"))).isEmpty();
        assertThat(invalidFields(new RatingController.Review(0, 3, null))).contains("bookingId");
        assertThat(invalidFields(new RatingController.Review(1, 3, "c".repeat(1001)))).contains("comment");
    }

    // ---- mentor profile and slots ----
    @Test
    void mentorProfileFieldsAreBounded() {
        assertThat(invalidFields(new MentorController.Profile("bio", 3, List.of(1L, 2L)))).isEmpty();
        assertThat(invalidFields(new MentorController.Profile("bio", 0, List.of(1L)))).contains("academicYear");
        assertThat(invalidFields(new MentorController.Profile("bio", 7, List.of(1L)))).contains("academicYear");
        assertThat(invalidFields(new MentorController.Profile("b".repeat(1001), 3, List.of()))).contains("bio");
        List<Long> withNull = Arrays.asList(1L, null);
        assertThat(invalidFields(new MentorController.Profile("bio", 3, withNull)))
                .anyMatch(path -> path.startsWith("courseIds"));
    }

    @Test
    void slotNeedsBothTimes() {
        LocalDateTime now = LocalDateTime.now();
        assertThat(invalidFields(new MentorController.Slot(now, now.plusHours(1)))).isEmpty();
        assertThat(invalidFields(new MentorController.Slot(null, null))).contains("startsAt", "endsAt");
    }
}
