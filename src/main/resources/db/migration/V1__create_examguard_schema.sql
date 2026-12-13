
-- =========================================================
-- ExamGuard V1: Initial Database Schema
-- Database: MySQL 8
-- =========================================================

-- 1. INSTITUTIONS
CREATE TABLE institutions (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    name VARCHAR(150) NOT NULL,
    code VARCHAR(50) NOT NULL UNIQUE,
    email VARCHAR(150),
    phone VARCHAR(20),
    address TEXT,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB;

-- 2. DEPARTMENTS
CREATE TABLE departments (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    institution_id BIGINT NOT NULL,
    name VARCHAR(150) NOT NULL,
    description TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_departments_institution
        FOREIGN KEY (institution_id) REFERENCES institutions(id),

    CONSTRAINT uq_department_name
        UNIQUE (institution_id, name)
) ENGINE=InnoDB;

-- 3. USERS
CREATE TABLE users (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    institution_id BIGINT,
    department_id BIGINT,
    first_name VARCHAR(100) NOT NULL,
    last_name VARCHAR(100),
    username VARCHAR(100) NOT NULL UNIQUE,
    email VARCHAR(150) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    phone VARCHAR(20),
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    email_verified BOOLEAN NOT NULL DEFAULT FALSE,
    last_login_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP,

    CONSTRAINT fk_users_institution
        FOREIGN KEY (institution_id) REFERENCES institutions(id),

    CONSTRAINT fk_users_department
        FOREIGN KEY (department_id) REFERENCES departments(id),

    INDEX idx_users_institution (institution_id),
    INDEX idx_users_department (department_id)
) ENGINE=InnoDB;

-- 4. ROLES
CREATE TABLE roles (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    name VARCHAR(30) NOT NULL UNIQUE,
    description VARCHAR(255)
) ENGINE=InnoDB;

-- 5. USER ROLES
CREATE TABLE user_roles (
    user_id BIGINT NOT NULL,
    role_id BIGINT NOT NULL,
    assigned_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    PRIMARY KEY (user_id, role_id),

    CONSTRAINT fk_user_roles_user
        FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,

    CONSTRAINT fk_user_roles_role
        FOREIGN KEY (role_id) REFERENCES roles(id)
) ENGINE=InnoDB;

-- 6. REFRESH TOKENS
CREATE TABLE refresh_tokens (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    token_hash VARCHAR(255) NOT NULL UNIQUE,
    expires_at TIMESTAMP NOT NULL,
    revoked_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_refresh_tokens_user
        FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,

    INDEX idx_refresh_tokens_user (user_id),
    INDEX idx_refresh_tokens_expiry (expires_at)
) ENGINE=InnoDB;

-- 7. SUBJECTS
CREATE TABLE subjects (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    institution_id BIGINT NOT NULL,
    name VARCHAR(150) NOT NULL,
    code VARCHAR(50) NOT NULL,
    description TEXT,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP,

    CONSTRAINT fk_subjects_institution
        FOREIGN KEY (institution_id) REFERENCES institutions(id),

    CONSTRAINT uq_subject_code
        UNIQUE (institution_id, code)
) ENGINE=InnoDB;

-- 8. QUESTIONS
CREATE TABLE questions (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    subject_id BIGINT NOT NULL,
    created_by BIGINT NOT NULL,
    question_text TEXT NOT NULL,
    question_type VARCHAR(30) NOT NULL,
    difficulty VARCHAR(20) NOT NULL DEFAULT 'MEDIUM',
    positive_marks DECIMAL(8,2) NOT NULL DEFAULT 1.00,
    negative_marks DECIMAL(8,2) NOT NULL DEFAULT 0.00,
    explanation TEXT,
    correct_answer JSON,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP,

    CONSTRAINT fk_questions_subject
        FOREIGN KEY (subject_id) REFERENCES subjects(id),

    CONSTRAINT fk_questions_creator
        FOREIGN KEY (created_by) REFERENCES users(id),

    CONSTRAINT chk_questions_positive_marks
        CHECK (positive_marks > 0),

    CONSTRAINT chk_questions_negative_marks
        CHECK (negative_marks >= 0),

    INDEX idx_questions_subject (subject_id),
    INDEX idx_questions_creator (created_by)
) ENGINE=InnoDB;

-- 9. QUESTION OPTIONS
CREATE TABLE question_options (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    question_id BIGINT NOT NULL,
    option_text TEXT NOT NULL,
    option_order INT NOT NULL,
    is_correct BOOLEAN NOT NULL DEFAULT FALSE,

    CONSTRAINT fk_options_question
        FOREIGN KEY (question_id) REFERENCES questions(id)
        ON DELETE CASCADE,

    CONSTRAINT uq_question_option_order
        UNIQUE (question_id, option_order)
) ENGINE=InnoDB;

-- 10. EXAMS
CREATE TABLE exams (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    institution_id BIGINT NOT NULL,
    subject_id BIGINT NOT NULL,
    created_by BIGINT NOT NULL,
    title VARCHAR(200) NOT NULL,
    description TEXT,
    duration_minutes INT NOT NULL,
    total_marks DECIMAL(10,2) NOT NULL,
    start_time DATETIME NOT NULL,
    end_time DATETIME NOT NULL,
    pass_marks DECIMAL(10,2),
    randomize_questions BOOLEAN NOT NULL DEFAULT FALSE,
    randomize_options BOOLEAN NOT NULL DEFAULT FALSE,
    negative_marking BOOLEAN NOT NULL DEFAULT FALSE,
    status VARCHAR(30) NOT NULL DEFAULT 'DRAFT',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP,

    CONSTRAINT fk_exams_institution
        FOREIGN KEY (institution_id) REFERENCES institutions(id),

    CONSTRAINT fk_exams_subject
        FOREIGN KEY (subject_id) REFERENCES subjects(id),

    CONSTRAINT fk_exams_creator
        FOREIGN KEY (created_by) REFERENCES users(id),

    CONSTRAINT chk_exam_duration
        CHECK (duration_minutes > 0),

    CONSTRAINT chk_exam_dates
        CHECK (end_time > start_time),

    INDEX idx_exams_institution (institution_id),
    INDEX idx_exams_subject (subject_id),
    INDEX idx_exams_schedule (start_time, end_time)
) ENGINE=InnoDB;

-- 11. EXAM QUESTIONS
CREATE TABLE exam_questions (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    exam_id BIGINT NOT NULL,
    question_id BIGINT NOT NULL,
    question_order INT NOT NULL,
    marks DECIMAL(8,2) NOT NULL,

    CONSTRAINT fk_exam_questions_exam
        FOREIGN KEY (exam_id) REFERENCES exams(id) ON DELETE CASCADE,

    CONSTRAINT fk_exam_questions_question
        FOREIGN KEY (question_id) REFERENCES questions(id),

    CONSTRAINT uq_exam_question_order
        UNIQUE (exam_id, question_order),

    CONSTRAINT uq_exam_question
        UNIQUE (exam_id, question_id),

    CONSTRAINT chk_exam_question_marks
        CHECK (marks > 0)
) ENGINE=InnoDB;

-- 12. EXAM ASSIGNMENTS
CREATE TABLE exam_assignments (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    exam_id BIGINT NOT NULL,
    student_id BIGINT NOT NULL,
    assigned_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    status VARCHAR(30) NOT NULL DEFAULT 'ASSIGNED',

    CONSTRAINT fk_assignments_exam
        FOREIGN KEY (exam_id) REFERENCES exams(id) ON DELETE CASCADE,

    CONSTRAINT fk_assignments_student
        FOREIGN KEY (student_id) REFERENCES users(id),

    CONSTRAINT uq_exam_student
        UNIQUE (exam_id, student_id),

    INDEX idx_assignments_student (student_id)
) ENGINE=InnoDB;

-- 13. PROCTOR ASSIGNMENTS
CREATE TABLE proctor_assignments (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    exam_id BIGINT NOT NULL,
    proctor_id BIGINT NOT NULL,
    assigned_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_proctor_assignments_exam
        FOREIGN KEY (exam_id) REFERENCES exams(id) ON DELETE CASCADE,

    CONSTRAINT fk_proctor_assignments_user
        FOREIGN KEY (proctor_id) REFERENCES users(id),

    CONSTRAINT uq_exam_proctor
        UNIQUE (exam_id, proctor_id)
) ENGINE=InnoDB;

-- 14. EXAM ATTEMPTS
CREATE TABLE exam_attempts (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    assignment_id BIGINT NOT NULL,
    attempt_number INT NOT NULL DEFAULT 1,
    status VARCHAR(30) NOT NULL DEFAULT 'IN_PROGRESS',
    started_at DATETIME NOT NULL,
    expires_at DATETIME NOT NULL,
    submitted_at DATETIME NULL,
    ip_address VARCHAR(45),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_attempts_assignment
        FOREIGN KEY (assignment_id) REFERENCES exam_assignments(id),

    CONSTRAINT uq_assignment_attempt
        UNIQUE (assignment_id, attempt_number),

    CONSTRAINT chk_attempt_number
        CHECK (attempt_number > 0),

    INDEX idx_attempts_status (status),
    INDEX idx_attempts_expiry (expires_at)
) ENGINE=InnoDB;

-- 15. ATTEMPT QUESTIONS
-- Stores question snapshots for examination integrity.
CREATE TABLE attempt_questions (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    attempt_id BIGINT NOT NULL,
    original_question_id BIGINT,
    question_order INT NOT NULL,
    question_text_snapshot TEXT NOT NULL,
    question_type VARCHAR(30) NOT NULL,
    options_snapshot JSON,
    correct_answer_snapshot JSON,
    marks DECIMAL(8,2) NOT NULL,
    negative_marks DECIMAL(8,2) NOT NULL DEFAULT 0.00,

    CONSTRAINT fk_attempt_questions_attempt
        FOREIGN KEY (attempt_id) REFERENCES exam_attempts(id)
        ON DELETE CASCADE,

    CONSTRAINT fk_attempt_questions_original
        FOREIGN KEY (original_question_id) REFERENCES questions(id)
        ON DELETE SET NULL,

    CONSTRAINT uq_attempt_question_order
        UNIQUE (attempt_id, question_order)
) ENGINE=InnoDB;

-- 16. STUDENT ANSWERS
CREATE TABLE student_answers (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    attempt_question_id BIGINT NOT NULL,
    answer_data JSON,
    is_marked_for_review BOOLEAN NOT NULL DEFAULT FALSE,
    answered_at DATETIME NULL,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP,

    CONSTRAINT fk_student_answers_attempt_question
        FOREIGN KEY (attempt_question_id)
        REFERENCES attempt_questions(id) ON DELETE CASCADE,

    CONSTRAINT uq_student_attempt_answer
        UNIQUE (attempt_question_id)
) ENGINE=InnoDB;

-- 17. PROCTOR SESSIONS
CREATE TABLE proctor_sessions (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    attempt_id BIGINT NOT NULL,
    proctor_id BIGINT,
    started_at DATETIME NOT NULL,
    ended_at DATETIME NULL,
    webcam_consent BOOLEAN NOT NULL DEFAULT FALSE,
    status VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',

    CONSTRAINT fk_proctor_sessions_attempt
        FOREIGN KEY (attempt_id) REFERENCES exam_attempts(id)
        ON DELETE CASCADE,

    CONSTRAINT fk_proctor_sessions_proctor
        FOREIGN KEY (proctor_id) REFERENCES users(id),

    INDEX idx_proctor_sessions_status (status)
) ENGINE=InnoDB;

-- 18. PROCTORING EVENTS
CREATE TABLE proctoring_events (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    proctor_session_id BIGINT NOT NULL,
    event_type VARCHAR(50) NOT NULL,
    event_description TEXT,
    severity VARCHAR(20) NOT NULL DEFAULT 'LOW',
    evidence_url VARCHAR(500),
    occurred_at DATETIME NOT NULL,
    reviewed BOOLEAN NOT NULL DEFAULT FALSE,
    review_notes TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_proctoring_events_session
        FOREIGN KEY (proctor_session_id)
        REFERENCES proctor_sessions(id) ON DELETE CASCADE,

    INDEX idx_proctor_events_type (event_type),
    INDEX idx_proctor_events_reviewed (reviewed)
) ENGINE=InnoDB;

-- 19. ANSWER REVIEWS
CREATE TABLE answer_reviews (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    student_answer_id BIGINT NOT NULL,
    reviewer_id BIGINT NOT NULL,
    marks_awarded DECIMAL(8,2) NOT NULL DEFAULT 0.00,
    feedback TEXT,
    reviewed_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_answer_reviews_answer
        FOREIGN KEY (student_answer_id)
        REFERENCES student_answers(id) ON DELETE CASCADE,

    CONSTRAINT fk_answer_reviews_reviewer
        FOREIGN KEY (reviewer_id) REFERENCES users(id),

    CONSTRAINT uq_answer_review
        UNIQUE (student_answer_id),

    CONSTRAINT chk_review_marks
        CHECK (marks_awarded >= 0)
) ENGINE=InnoDB;

-- 20. EXAM RESULTS
CREATE TABLE exam_results (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    attempt_id BIGINT NOT NULL,
    total_marks DECIMAL(10,2) NOT NULL,
    marks_obtained DECIMAL(10,2) NOT NULL DEFAULT 0.00,
    percentage DECIMAL(5,2) NOT NULL DEFAULT 0.00,
    grade VARCHAR(10),
    result_status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    evaluated_at DATETIME NULL,
    published_at DATETIME NULL,

    CONSTRAINT fk_exam_results_attempt
        FOREIGN KEY (attempt_id) REFERENCES exam_attempts(id),

    CONSTRAINT uq_exam_attempt_result
        UNIQUE (attempt_id)
) ENGINE=InnoDB;

-- 21. NOTIFICATIONS
CREATE TABLE notifications (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    recipient_id BIGINT NOT NULL,
    title VARCHAR(200) NOT NULL,
    message TEXT NOT NULL,
    notification_type VARCHAR(50) NOT NULL,
    is_read BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    read_at DATETIME NULL,

    CONSTRAINT fk_notifications_recipient
        FOREIGN KEY (recipient_id) REFERENCES users(id)
        ON DELETE CASCADE,

    INDEX idx_notifications_recipient_read (recipient_id, is_read)
) ENGINE=InnoDB;

-- Initial system roles
INSERT INTO roles (name, description) VALUES
('ADMIN', 'System administrator'),
('TEACHER', 'Creates and manages examinations'),
('STUDENT', 'Participates in examinations'),
('PROCTOR', 'Monitors examination sessions');
