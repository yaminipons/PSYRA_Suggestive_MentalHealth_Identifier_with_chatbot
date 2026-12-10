-- PSYRA (Psychological Relief Assistant) MySQL Database Schema
-- Compatible with MySQL 8.0+

CREATE DATABASE IF NOT EXISTS psyra_db
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE psyra_db;

-- 1. Users table
CREATE TABLE IF NOT EXISTS users (
    user_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    full_name VARCHAR(120) NOT NULL,
    email VARCHAR(190) NOT NULL,
    password VARCHAR(255) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uk_users_email UNIQUE (email)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_users_email ON users (email);

-- 2. Assessments table
CREATE TABLE IF NOT EXISTS assessments (
    assessment_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    emotion_category VARCHAR(30) NOT NULL,
    total_score INT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_assessments_user FOREIGN KEY (user_id)
        REFERENCES users (user_id) ON DELETE CASCADE,
    CONSTRAINT chk_assessments_category CHECK (emotion_category IN ('HAPPY', 'NEUTRAL', 'STRESSED', 'LOW')),
    CONSTRAINT chk_assessments_score CHECK (total_score BETWEEN 5 AND 25)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_assessments_user_created ON assessments (user_id, created_at DESC);
CREATE INDEX idx_assessments_user_category ON assessments (user_id, emotion_category);

-- 3. Assessment Answers table
CREATE TABLE IF NOT EXISTS assessment_answers (
    answer_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    assessment_id BIGINT NOT NULL,
    question_number INT NOT NULL,
    selected_option CHAR(1) NOT NULL,
    answer_score INT NOT NULL,
    CONSTRAINT fk_answers_assessment FOREIGN KEY (assessment_id)
        REFERENCES assessments (assessment_id) ON DELETE CASCADE,
    CONSTRAINT uk_assessment_question UNIQUE (assessment_id, question_number),
    CONSTRAINT chk_question_number CHECK (question_number BETWEEN 1 AND 5),
    CONSTRAINT chk_selected_option CHECK (selected_option IN ('A', 'B', 'C', 'D', 'E')),
    CONSTRAINT chk_answer_score CHECK (answer_score BETWEEN 1 AND 5)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_answers_assessment ON assessment_answers (assessment_id);

-- 4. Journal Entries table
CREATE TABLE IF NOT EXISTS journal_entries (
    journal_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    title VARCHAR(200) NOT NULL,
    content TEXT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_journal_user FOREIGN KEY (user_id)
        REFERENCES users (user_id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_journal_user_created ON journal_entries (user_id, created_at DESC);

-- 5. User Preferences table
CREATE TABLE IF NOT EXISTS user_preferences (
    preference_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    theme VARCHAR(20) NOT NULL DEFAULT 'light',
    music_preference VARCHAR(60) NOT NULL DEFAULT 'RELAXING',
    preferred_activities VARCHAR(500) NOT NULL DEFAULT '',
    allow_assessment_context BOOLEAN NOT NULL DEFAULT FALSE,
    allow_chat_history BOOLEAN NOT NULL DEFAULT FALSE,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uk_preferences_user UNIQUE (user_id),
    CONSTRAINT fk_preferences_user FOREIGN KEY (user_id)
        REFERENCES users (user_id) ON DELETE CASCADE,
    CONSTRAINT chk_theme CHECK (theme IN ('light', 'dark'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 6. Chat Sessions table (consent-based optional persistence)
CREATE TABLE IF NOT EXISTS chat_sessions (
    session_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    session_title VARCHAR(160) NOT NULL DEFAULT 'New Wellness Conversation',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_chat_sessions_user FOREIGN KEY (user_id)
        REFERENCES users (user_id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_chat_sessions_user_created ON chat_sessions (user_id, created_at DESC);

-- 7. Chat Messages table (consent-based optional persistence)
CREATE TABLE IF NOT EXISTS chat_messages (
    message_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    session_id BIGINT NOT NULL,
    sender VARCHAR(20) NOT NULL,
    message_content TEXT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_chat_messages_session FOREIGN KEY (session_id)
        REFERENCES chat_sessions (session_id) ON DELETE CASCADE,
    CONSTRAINT chk_chat_sender CHECK (sender IN ('USER', 'ASSISTANT'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_chat_messages_session_created ON chat_messages (session_id, created_at ASC);
