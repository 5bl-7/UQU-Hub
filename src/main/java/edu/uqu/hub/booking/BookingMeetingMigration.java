package edu.uqu.hub.booking;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * Adds the meeting columns (in person or online, place, link, mentor note) to bookings tables created before
 * mentors could give meeting details. Existing bookings keep empty values. Not needed (or valid) on the H2 test
 * schema, which already has the columns.
 */
@Configuration
@Profile("!test")
public class BookingMeetingMigration {
    @Bean
    CommandLineRunner addBookingMeetingColumns(JdbcTemplate db) {
        return args -> {
            if (!hasColumn(db, "meeting_mode")) {
                db.execute("ALTER TABLE bookings ADD COLUMN meeting_mode VARCHAR(10) NULL AFTER completed_at");
                db.execute("ALTER TABLE bookings ADD CONSTRAINT chk_booking_meeting_mode "
                        + "CHECK (meeting_mode IN ('IN_PERSON', 'ONLINE'))");
            }
            if (!hasColumn(db, "meeting_place")) {
                db.execute("ALTER TABLE bookings ADD COLUMN meeting_place VARCHAR(150) NULL AFTER meeting_mode");
            }
            if (!hasColumn(db, "meeting_link")) {
                db.execute("ALTER TABLE bookings ADD COLUMN meeting_link VARCHAR(1000) NULL AFTER meeting_place");
            }
            if (!hasColumn(db, "mentor_note")) {
                db.execute("ALTER TABLE bookings ADD COLUMN mentor_note VARCHAR(500) NULL AFTER meeting_link");
            }
        };
    }

    private static boolean hasColumn(JdbcTemplate db, String column) {
        Integer count = db.queryForObject(
                "SELECT COUNT(*) FROM information_schema.columns "
                        + "WHERE table_schema=DATABASE() AND table_name='bookings' AND column_name=?",
                Integer.class, column);
        return count != null && count > 0;
    }
}
