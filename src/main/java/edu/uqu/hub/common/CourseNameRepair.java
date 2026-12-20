package edu.uqu.hub.common;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * Keeps the course catalogue in line with the Computer Science study plan of Al-Jumum University College
 * (uqu.edu.sa/App/Degrees/740) at start-up.
 *
 * <p>{@code database/schema.sql} only runs on an empty database, so existing databases are updated here:
 * <ol>
 *   <li>a course with an older code is moved to its study-plan code. If the study-plan course does not exist yet
 *       the row is renamed (same id); otherwise its bookings, resources and mentor links are moved to the
 *       study-plan course and the old row is deleted. Either way no booking or file loses its course;</li>
 *   <li>an older course with no study-plan equivalent is removed if nothing uses it;</li>
 *   <li>missing study-plan courses are inserted ({@code INSERT IGNORE} skips codes that already exist);</li>
 *   <li>English and Arabic names are set to the study plan; Arabic names go through JDBC (always UTF-8), which
 *       also repairs names an older schema script stored as garbled text.</li>
 * </ol>
 * Every step changes nothing when the data is already right, so it is safe on every start.
 */
@Configuration
@Profile("!test")
public class CourseNameRepair {
    private static final Logger log = LoggerFactory.getLogger(CourseNameRepair.class);

    record Course(String code, String name, String nameAr, String description) {}

    /** Department courses of the Al-Jumum Computer Science study plan, with their official names. */
    static final List<Course> CATALOGUE = List.of(
            new Course("MTH1141", "Calculus 1", "التفاضل والتكامل 1", "Limits, derivatives and integrals"),
            new Course("CS1701", "Computer Programming in Java", "برمجة الحاسب بلغة جافا", "Programming basics in Java: variables, control flow and methods"),
            new Course("CS1302", "Discrete Structures 1", "هياكل متقطعة 1", "Logic, sets, relations, functions and proofs"),
            new Course("CS1704", "Object Oriented Programming with Java", "البرمجة الشيئية بلغة جافا", "Classes, inheritance and polymorphism in Java"),
            new Course("MTH1602", "Statistics and Probabilities in Computing", "الإحصاء والاحتمالات في الحاسبات", "Probability and statistics for computing"),
            new Course("PHYS1113", "General Physics", "الفيزياء العامة", "Mechanics and fundamental physics"),
            new Course("CS1303", "Discrete Structures 2", "هياكل متقطعة 2", "Counting, recurrences, graphs and trees"),
            new Course("AI2001", "Introduction to Artificial Intelligence", "مقدمة في الذكاء الاصطناعي", "Overview of artificial intelligence and its applications"),
            new Course("SEC1101", "Introduction to Cybersecurity", "مقدمة في الأمن السيبراني", "Threats, attacks and basic security controls"),
            new Course("CS2105", "Data Structures & Algorithms with Java", "هياكل البيانات والخوارزميات جافا", "Lists, stacks, queues, trees and hashing in Java"),
            new Course("MTH1441", "Linear Algebra", "الجبر الخطي", "Matrices, vectors and linear systems"),
            new Course("CEN2011", "Digital Logic Design", "التصميم الرقمي المنطقي", "Boolean algebra and digital circuits"),
            new Course("SE1201", "Foundations of Software Engineering", "أسس هندسة البرمجيات", "Software process, requirements and design basics"),
            new Course("DS2201", "Introduction to Database", "مقدمة في قواعد البيانات", "Relational model, ER modelling and SQL"),
            new Course("CS2206", "Computer Graphics", "الرسومات بالحاسب", "2D and 3D graphics and rendering"),
            new Course("CS2107", "Design & Analysis of Algorithms", "تصميم وتحليل الخوارزميات", "Algorithm design techniques and complexity"),
            new Course("CEN2012", "Computer Organization and Architecture", "تنظيم وعمارة الحاسب الآلي", "CPU, memory and instruction sets"),
            new Course("CEN3011", "Computer Networks", "شبكات الحاسب الآلي", "Network layers, protocols and the Internet"),
            new Course("CS3608", "Operating System", "نظم التشغيل", "Processes, scheduling, memory and file systems"),
            new Course("CS3809", "Software Implementation Systems", "نظم بناء البرمجيات", "Building, testing and delivering software systems"),
            new Course("CS3810", "Web Development", "تطوير الويب", "Front-end and back-end web technologies"),
            new Course("AI4101", "Artificial Intelligence Principles", "مبادئ الذكاء الاصطناعي", "Search, knowledge representation and reasoning"),
            new Course("CS3713", "Programming Languages", "لغات البرمجة", "Language paradigms, syntax and semantics"),
            new Course("CS4411", "Advanced Database", "قواعد البيانات المتقدمة", "Transactions, query processing and advanced database topics"),
            new Course("CS4612", "Parallel and Distributed Computing", "الحوسبة المتوازية والموزعة", "Parallel programming and distributed systems"),
            new Course("AI4202", "Machine Learning Principles", "مبادئ تعلم الآلة", "Supervised and unsupervised learning"),
            new Course("CS4108", "Advance Programming", "برمجة متقدمة", "Advanced programming techniques and frameworks"),
            new Course("CS4815", "Cloud Computing", "الحوسبة السحابية", "Cloud services, virtualization and deployment"),
            new Course("CS4714", "Compiler Construction", "تركيب المترجمات", "Lexical analysis, parsing and code generation"),
            new Course("CS4216", "Scientific Methods", "الطرق العلمية", "Research and scientific methods in computing"));

    /** Codes used by earlier versions of UQU-Hub and the study-plan course that replaces each one. */
    static final Map<String, String> MOVED = new LinkedHashMap<>();

    static {
        MOVED.put("CS201", "CS2105");
        MOVED.put("CS202", "CS1704");
        MOVED.put("CS301", "DS2201");
        MOVED.put("CS302", "SE1201");
        MOVED.put("CS101", "CS1701");
        MOVED.put("CS102", "CS1704");
        MOVED.put("CS111", "CS1302");
        MOVED.put("CS203", "CEN2012");
        MOVED.put("CS211", "CS2107");
        MOVED.put("CS303", "CS3608");
        MOVED.put("CS304", "CEN3011");
        MOVED.put("CS305", "CS3810");
        MOVED.put("CS401", "AI4101");
        MOVED.put("CS402", "CS2206");
        MOVED.put("CS403", "SEC1101");
        MOVED.put("CS1101", "CS1302");
        MOVED.put("MTH1105", "MTH1141");
        MOVED.put("CS1211", "CS1701");
        MOVED.put("MTH1211", "MTH1441");
        MOVED.put("PHY1110", "PHYS1113");
        MOVED.put("CS1312", "CS1704");
        MOVED.put("MTH1501", "MTH1602");
        MOVED.put("CS2113", "CS1704");
        MOVED.put("CEN2000", "CEN2011");
        MOVED.put("CS2102", "CS1303");
        MOVED.put("CS2214", "CS2105");
        MOVED.put("SEC2101", "SEC1101");
        MOVED.put("CEN2001", "CEN2012");
        MOVED.put("SE2102", "SE1201");
        MOVED.put("CS2231", "DS2201");
        MOVED.put("CS2341", "CS4714");
        MOVED.put("SE3037", "SE1201");
        MOVED.put("CS2315", "CS2107");
        MOVED.put("CS2342", "CS3608");
        MOVED.put("CS3143", "CS3608");
        MOVED.put("CS3116", "CS2107");
        MOVED.put("CEN3002", "CEN3011");
        MOVED.put("CS3132", "DS2201");
        MOVED.put("CS3224", "CS3809");
        MOVED.put("SEC3023", "SEC1101");
        MOVED.put("CS4217", "CS4108");
        MOVED.put("AI2101", "AI4101");
        MOVED.put("CS3251", "CS3810");
        MOVED.put("CS4244", "CS4612");
        MOVED.put("CS4225", "CS3713");
        MOVED.put("CS4253", "CS2206");
        MOVED.put("CS4345", "CS4815");
    }

    /** Earlier codes with no equivalent in the study plan. */
    static final List<String> RETIRED = List.of("CS311", "SE1101", "DS1302", "CS2121", "CS2322", "CS3123", "CS4103", "CS4152", "HCI2004");

    @Bean
    CommandLineRunner alignCourseCatalogue(JdbcTemplate db) {
        return args -> {
            int moved = 0;
            int removed = 0;
            int added = 0;
            int fixed = 0;
            for (Map.Entry<String, String> change : MOVED.entrySet()) {
                moved += move(db, change.getKey(), find(change.getValue()));
            }
            for (String code : RETIRED) {
                removed += db.update(
                        "DELETE FROM courses WHERE course_code=?"
                                + " AND id NOT IN (SELECT course_id FROM bookings)"
                                + " AND id NOT IN (SELECT course_id FROM resources)",
                        code);
            }
            for (Course c : CATALOGUE) {
                added += db.update(
                        "INSERT IGNORE INTO courses(course_code,name,name_ar,description) VALUES(?,?,?,?)",
                        c.code(), c.name(), c.nameAr(), c.description());
                fixed += db.update(
                        "UPDATE courses SET name=?,name_ar=? WHERE course_code=?"
                                + " AND (name<>? OR name_ar IS NULL OR name_ar<>?)",
                        c.name(), c.nameAr(), c.code(), c.name(), c.nameAr());
            }
            if (moved + removed + added + fixed > 0) {
                log.info("Course catalogue: {} moved, {} removed, {} added, {} name(s) corrected",
                        moved, removed, added, fixed);
            }
        };
    }

    /** Moves one older course to its study-plan course; returns 1 if anything changed. */
    private static int move(JdbcTemplate db, String oldCode, Course target) {
        List<Long> oldIds = db.queryForList("SELECT id FROM courses WHERE course_code=?", Long.class, oldCode);
        if (oldIds.isEmpty()) {
            return 0;
        }
        long oldId = oldIds.get(0);
        List<Long> targetIds = db.queryForList("SELECT id FROM courses WHERE course_code=?", Long.class, target.code());
        if (targetIds.isEmpty()) {
            db.update("UPDATE courses SET course_code=?,name=?,name_ar=?,description=? WHERE id=?",
                    target.code(), target.name(), target.nameAr(), target.description(), oldId);
            return 1;
        }
        long targetId = targetIds.get(0);
        db.update("UPDATE bookings SET course_id=? WHERE course_id=?", targetId, oldId);
        db.update("UPDATE resources SET course_id=? WHERE course_id=?", targetId, oldId);
        db.update("INSERT IGNORE INTO mentor_courses(mentor_id,course_id)"
                + " SELECT mentor_id,? FROM mentor_courses WHERE course_id=?", targetId, oldId);
        db.update("DELETE FROM courses WHERE id=?", oldId);   // its remaining mentor links are removed by cascade
        return 1;
    }

    private static Course find(String code) {
        return CATALOGUE.stream().filter(c -> c.code().equals(code)).findFirst().orElseThrow();
    }
}
