-- Force UTF-8 for this script: the MySQL Docker image runs it with a latin1 client by default,
-- which would store the Arabic course names as garbled text.
SET NAMES utf8mb4 COLLATE utf8mb4_unicode_ci;

CREATE DATABASE IF NOT EXISTS uqu_hub
  CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE uqu_hub;

CREATE TABLE IF NOT EXISTS users (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    full_name VARCHAR(120) NOT NULL,
    university_email VARCHAR(190) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    role VARCHAR(20) NOT NULL,
    account_status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted_at TIMESTAMP NULL DEFAULT NULL,
    CONSTRAINT chk_users_role CHECK (role IN ('STUDENT', 'MENTOR', 'ADMIN')),
    CONSTRAINT chk_users_status CHECK (account_status IN ('PENDING', 'ACTIVE', 'SUSPENDED'))
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS mentor_profiles (
    user_id BIGINT PRIMARY KEY,
    bio VARCHAR(1000),
    academic_year TINYINT,
    approved_at TIMESTAMP NULL,
    CONSTRAINT fk_mentor_profile_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS courses (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    course_code VARCHAR(20) NOT NULL UNIQUE,
    name VARCHAR(150) NOT NULL,
    name_ar VARCHAR(150),
    description VARCHAR(500)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS mentor_courses (
    mentor_id BIGINT NOT NULL,
    course_id BIGINT NOT NULL,
    PRIMARY KEY (mentor_id, course_id),
    CONSTRAINT fk_mc_mentor FOREIGN KEY (mentor_id) REFERENCES mentor_profiles(user_id) ON DELETE CASCADE,
    CONSTRAINT fk_mc_course FOREIGN KEY (course_id) REFERENCES courses(id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS availability_slots (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    mentor_id BIGINT NOT NULL,
    starts_at DATETIME NOT NULL,
    ends_at DATETIME NOT NULL,
    slot_status VARCHAR(20) NOT NULL DEFAULT 'AVAILABLE',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_slot_mentor FOREIGN KEY (mentor_id) REFERENCES mentor_profiles(user_id) ON DELETE CASCADE,
    CONSTRAINT chk_slot_time CHECK (ends_at > starts_at),
    CONSTRAINT chk_slot_status CHECK (slot_status IN ('AVAILABLE', 'BOOKED', 'UNAVAILABLE')),
    INDEX idx_slots_mentor_start (mentor_id, starts_at)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS bookings (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    student_id BIGINT NOT NULL,
    mentor_id BIGINT NOT NULL,
    course_id BIGINT NOT NULL,
    slot_id BIGINT NOT NULL,
    topic_note VARCHAR(1000),
    booking_status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    requested_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    decided_at TIMESTAMP NULL,
    completed_at TIMESTAMP NULL,
    meeting_mode VARCHAR(10) NULL,
    meeting_place VARCHAR(150) NULL,
    meeting_link VARCHAR(1000) NULL,
    mentor_note VARCHAR(500) NULL,
    CONSTRAINT fk_booking_student FOREIGN KEY (student_id) REFERENCES users(id),
    CONSTRAINT fk_booking_mentor FOREIGN KEY (mentor_id) REFERENCES mentor_profiles(user_id),
    CONSTRAINT fk_booking_course FOREIGN KEY (course_id) REFERENCES courses(id),
    CONSTRAINT fk_booking_slot FOREIGN KEY (slot_id) REFERENCES availability_slots(id),
    CONSTRAINT chk_booking_status CHECK (booking_status IN ('PENDING', 'ACCEPTED', 'REJECTED', 'CANCELLED', 'COMPLETED')),
    CONSTRAINT chk_booking_meeting_mode CHECK (meeting_mode IN ('IN_PERSON', 'ONLINE')),
    INDEX idx_bookings_slot_status (slot_id, booking_status),
    INDEX idx_bookings_student (student_id, requested_at),
    INDEX idx_bookings_mentor (mentor_id, requested_at)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS resources (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    course_id BIGINT NOT NULL,
    uploader_id BIGINT NOT NULL,
    title VARCHAR(180) NOT NULL,
    description VARCHAR(1000),
    category VARCHAR(20) NOT NULL DEFAULT 'OTHER',
    stored_file_name VARCHAR(255) NOT NULL,
    original_file_name VARCHAR(255) NOT NULL,
    content_type VARCHAR(120) NOT NULL,
    file_size BIGINT NOT NULL,
    moderation_status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    uploaded_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_resource_course FOREIGN KEY (course_id) REFERENCES courses(id),
    CONSTRAINT fk_resource_uploader FOREIGN KEY (uploader_id) REFERENCES users(id),
    CONSTRAINT chk_resource_status CHECK (moderation_status IN ('PENDING', 'APPROVED', 'REMOVED')),
    CONSTRAINT chk_resource_category CHECK (category IN ('LECTURE', 'LAB', 'SUMMARY', 'PRACTICE', 'OTHER')),
    CONSTRAINT chk_resource_size CHECK (file_size > 0),
    INDEX idx_resources_course_status (course_id, moderation_status)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS ratings (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    booking_id BIGINT NOT NULL UNIQUE,
    student_id BIGINT NOT NULL,
    mentor_id BIGINT NOT NULL,
    score TINYINT NOT NULL,
    comment VARCHAR(1000),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_rating_booking FOREIGN KEY (booking_id) REFERENCES bookings(id) ON DELETE CASCADE,
    CONSTRAINT fk_rating_student FOREIGN KEY (student_id) REFERENCES users(id),
    CONSTRAINT fk_rating_mentor FOREIGN KEY (mentor_id) REFERENCES mentor_profiles(user_id),
    CONSTRAINT chk_rating_score CHECK (score BETWEEN 1 AND 5)
) ENGINE=InnoDB;

-- Department courses of the Computer Science study plan, Al-Jumum University College (uqu.edu.sa/App/Degrees/740).
INSERT IGNORE INTO courses (course_code, name, name_ar, description) VALUES
('MTH1141', 'Calculus 1', 'التفاضل والتكامل 1', 'Limits, derivatives and integrals'),
('CS1701', 'Computer Programming in Java', 'برمجة الحاسب بلغة جافا', 'Programming basics in Java: variables, control flow and methods'),
('CS1302', 'Discrete Structures 1', 'هياكل متقطعة 1', 'Logic, sets, relations, functions and proofs'),
('CS1704', 'Object Oriented Programming with Java', 'البرمجة الشيئية بلغة جافا', 'Classes, inheritance and polymorphism in Java'),
('MTH1602', 'Statistics and Probabilities in Computing', 'الإحصاء والاحتمالات في الحاسبات', 'Probability and statistics for computing'),
('PHYS1113', 'General Physics', 'الفيزياء العامة', 'Mechanics and fundamental physics'),
('CS1303', 'Discrete Structures 2', 'هياكل متقطعة 2', 'Counting, recurrences, graphs and trees'),
('AI2001', 'Introduction to Artificial Intelligence', 'مقدمة في الذكاء الاصطناعي', 'Overview of artificial intelligence and its applications'),
('SEC1101', 'Introduction to Cybersecurity', 'مقدمة في الأمن السيبراني', 'Threats, attacks and basic security controls'),
('CS2105', 'Data Structures & Algorithms with Java', 'هياكل البيانات والخوارزميات جافا', 'Lists, stacks, queues, trees and hashing in Java'),
('MTH1441', 'Linear Algebra', 'الجبر الخطي', 'Matrices, vectors and linear systems'),
('CEN2011', 'Digital Logic Design', 'التصميم الرقمي المنطقي', 'Boolean algebra and digital circuits'),
('SE1201', 'Foundations of Software Engineering', 'أسس هندسة البرمجيات', 'Software process, requirements and design basics'),
('DS2201', 'Introduction to Database', 'مقدمة في قواعد البيانات', 'Relational model, ER modelling and SQL'),
('CS2206', 'Computer Graphics', 'الرسومات بالحاسب', '2D and 3D graphics and rendering'),
('CS2107', 'Design & Analysis of Algorithms', 'تصميم وتحليل الخوارزميات', 'Algorithm design techniques and complexity'),
('CEN2012', 'Computer Organization and Architecture', 'تنظيم وعمارة الحاسب الآلي', 'CPU, memory and instruction sets'),
('CEN3011', 'Computer Networks', 'شبكات الحاسب الآلي', 'Network layers, protocols and the Internet'),
('CS3608', 'Operating System', 'نظم التشغيل', 'Processes, scheduling, memory and file systems'),
('CS3809', 'Software Implementation Systems', 'نظم بناء البرمجيات', 'Building, testing and delivering software systems'),
('CS3810', 'Web Development', 'تطوير الويب', 'Front-end and back-end web technologies'),
('AI4101', 'Artificial Intelligence Principles', 'مبادئ الذكاء الاصطناعي', 'Search, knowledge representation and reasoning'),
('CS3713', 'Programming Languages', 'لغات البرمجة', 'Language paradigms, syntax and semantics'),
('CS4411', 'Advanced Database', 'قواعد البيانات المتقدمة', 'Transactions, query processing and advanced database topics'),
('CS4612', 'Parallel and Distributed Computing', 'الحوسبة المتوازية والموزعة', 'Parallel programming and distributed systems'),
('AI4202', 'Machine Learning Principles', 'مبادئ تعلم الآلة', 'Supervised and unsupervised learning'),
('CS4108', 'Advance Programming', 'برمجة متقدمة', 'Advanced programming techniques and frameworks'),
('CS4815', 'Cloud Computing', 'الحوسبة السحابية', 'Cloud services, virtualization and deployment'),
('CS4714', 'Compiler Construction', 'تركيب المترجمات', 'Lexical analysis, parsing and code generation'),
('CS4216', 'Scientific Methods', 'الطرق العلمية', 'Research and scientific methods in computing');

CREATE TABLE IF NOT EXISTS notifications (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    recipient_id BIGINT NOT NULL,
    message VARCHAR(500) NOT NULL,
    related_booking_id BIGINT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    read_at TIMESTAMP NULL,
    CONSTRAINT fk_notification_user FOREIGN KEY (recipient_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_notification_booking FOREIGN KEY (related_booking_id) REFERENCES bookings(id) ON DELETE SET NULL,
    INDEX idx_notifications_recipient (recipient_id, created_at)
) ENGINE=InnoDB;
