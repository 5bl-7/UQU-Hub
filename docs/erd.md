# UQU-Hub Entity Relationship Diagram

```mermaid
erDiagram
    USERS ||--o| MENTOR_PROFILES : has
    MENTOR_PROFILES ||--o{ MENTOR_COURSES : teaches
    COURSES ||--o{ MENTOR_COURSES : includes
    MENTOR_PROFILES ||--o{ AVAILABILITY_SLOTS : publishes
    USERS ||--o{ BOOKINGS : requests
    MENTOR_PROFILES ||--o{ BOOKINGS : receives
    COURSES ||--o{ BOOKINGS : concerns
    AVAILABILITY_SLOTS ||--o{ BOOKINGS : reserved_for
    BOOKINGS ||--o| RATINGS : receives
    USERS ||--o{ RESOURCES : uploads
    COURSES ||--o{ RESOURCES : contains
    USERS ||--o{ NOTIFICATIONS : receives
    BOOKINGS ||--o{ NOTIFICATIONS : references

    USERS {
      bigint id PK
      varchar full_name
      varchar university_email UK
      varchar password_hash
      varchar role
      varchar account_status
    }
    MENTOR_PROFILES {
      bigint user_id PK,FK
      varchar bio
      tinyint academic_year
      timestamp approved_at
    }
    COURSES {
      bigint id PK
      varchar course_code UK
      varchar name
      varchar name_ar
    }
    MENTOR_COURSES {
      bigint mentor_id PK,FK
      bigint course_id PK,FK
    }
    AVAILABILITY_SLOTS {
      bigint id PK
      bigint mentor_id FK
      datetime starts_at
      datetime ends_at
      varchar slot_status
    }
    BOOKINGS {
      bigint id PK
      bigint student_id FK
      bigint mentor_id FK
      bigint course_id FK
      bigint slot_id FK
      varchar booking_status
    }
    RESOURCES {
      bigint id PK
      bigint course_id FK
      bigint uploader_id FK
      varchar category
      varchar stored_file_name
      varchar moderation_status
    }
    RATINGS {
      bigint id PK
      bigint booking_id FK,UK
      bigint student_id FK
      bigint mentor_id FK
      tinyint score
    }
    NOTIFICATIONS {
      bigint id PK
      bigint recipient_id FK
      bigint related_booking_id FK
      varchar message
      timestamp read_at
    }
```

The schema is implemented in `database/schema.sql`.
