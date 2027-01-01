BEGIN;

CREATE TABLE alembic_version (
    version_num VARCHAR(32) NOT NULL, 
    CONSTRAINT alembic_version_pkc PRIMARY KEY (version_num)
);

-- Running upgrade  -> 0001

CREATE TABLE users (
    id UUID NOT NULL, 
    email VARCHAR(255) NOT NULL, 
    password_hash VARCHAR(255) NOT NULL, 
    full_name VARCHAR(120) NOT NULL, 
    created_at TIMESTAMP WITH TIME ZONE NOT NULL, 
    PRIMARY KEY (id)
);

CREATE UNIQUE INDEX ix_users_email ON users (email);

CREATE TABLE courses (
    id UUID NOT NULL, 
    user_id UUID NOT NULL, 
    title VARCHAR(200) NOT NULL, 
    original_filename VARCHAR(255) NOT NULL, 
    file_type VARCHAR(10) NOT NULL, 
    extracted_text TEXT NOT NULL, 
    char_count INTEGER NOT NULL, 
    created_at TIMESTAMP WITH TIME ZONE NOT NULL, 
    PRIMARY KEY (id), 
    CONSTRAINT ck_courses_file_type CHECK (file_type IN ('pdf', 'docx', 'md')), 
    CONSTRAINT ck_courses_char_count CHECK (char_count > 0), 
    FOREIGN KEY(user_id) REFERENCES users (id) ON DELETE CASCADE
);

CREATE INDEX ix_courses_user_id ON courses (user_id);

CREATE TABLE quizzes (
    id UUID NOT NULL, 
    user_id UUID NOT NULL, 
    course_id UUID NOT NULL, 
    title VARCHAR(255) NOT NULL, 
    source VARCHAR(10) NOT NULL, 
    created_at TIMESTAMP WITH TIME ZONE NOT NULL, 
    PRIMARY KEY (id), 
    CONSTRAINT ck_quizzes_source CHECK (source IN ('ai', 'fallback')), 
    FOREIGN KEY(course_id) REFERENCES courses (id) ON DELETE CASCADE, 
    FOREIGN KEY(user_id) REFERENCES users (id) ON DELETE CASCADE
);

CREATE INDEX ix_quizzes_course_id ON quizzes (course_id);

CREATE INDEX ix_quizzes_user_id ON quizzes (user_id);

CREATE TABLE attempts (
    id UUID NOT NULL, 
    user_id UUID NOT NULL, 
    quiz_id UUID NOT NULL, 
    score INTEGER NOT NULL, 
    total INTEGER NOT NULL, 
    percentage NUMERIC(5, 2) NOT NULL, 
    submitted_at TIMESTAMP WITH TIME ZONE NOT NULL, 
    PRIMARY KEY (id), 
    CONSTRAINT ck_attempts_percentage CHECK (percentage >= 0 AND percentage <= 100), 
    CONSTRAINT ck_attempts_score CHECK (total > 0 AND score >= 0 AND score <= total), 
    FOREIGN KEY(quiz_id) REFERENCES quizzes (id) ON DELETE CASCADE, 
    FOREIGN KEY(user_id) REFERENCES users (id) ON DELETE CASCADE, 
    CONSTRAINT uq_attempts_quiz UNIQUE (quiz_id)
);

CREATE INDEX ix_attempts_user_id ON attempts (user_id);

CREATE TABLE questions (
    id UUID NOT NULL, 
    quiz_id UUID NOT NULL, 
    position INTEGER NOT NULL, 
    statement TEXT NOT NULL, 
    explanation TEXT NOT NULL, 
    PRIMARY KEY (id), 
    CONSTRAINT ck_questions_position CHECK (position BETWEEN 1 AND 5), 
    FOREIGN KEY(quiz_id) REFERENCES quizzes (id) ON DELETE CASCADE, 
    CONSTRAINT uq_questions_quiz_position UNIQUE (quiz_id, position)
);

CREATE TABLE options (
    id UUID NOT NULL, 
    question_id UUID NOT NULL, 
    label VARCHAR(1) NOT NULL, 
    content TEXT NOT NULL, 
    is_correct BOOLEAN NOT NULL, 
    PRIMARY KEY (id), 
    CONSTRAINT ck_options_label CHECK (label IN ('A', 'B', 'C', 'D')), 
    FOREIGN KEY(question_id) REFERENCES questions (id) ON DELETE CASCADE, 
    CONSTRAINT uq_options_question_label UNIQUE (question_id, label)
);

CREATE UNIQUE INDEX uq_options_one_correct ON options (question_id) WHERE is_correct;

CREATE TABLE answers (
    id UUID NOT NULL, 
    attempt_id UUID NOT NULL, 
    question_id UUID NOT NULL, 
    option_id UUID NOT NULL, 
    is_correct BOOLEAN NOT NULL, 
    PRIMARY KEY (id), 
    FOREIGN KEY(attempt_id) REFERENCES attempts (id) ON DELETE CASCADE, 
    FOREIGN KEY(option_id) REFERENCES options (id) ON DELETE CASCADE, 
    FOREIGN KEY(question_id) REFERENCES questions (id) ON DELETE CASCADE, 
    CONSTRAINT uq_answers_attempt_question UNIQUE (attempt_id, question_id)
);

CREATE INDEX ix_answers_option_id ON answers (option_id);

CREATE INDEX ix_answers_question_id ON answers (question_id);

INSERT INTO alembic_version (version_num) VALUES ('0001') RETURNING alembic_version.version_num;

-- Running upgrade 0001 -> 0002

ALTER TABLE questions ADD COLUMN advice TEXT DEFAULT '' NOT NULL;

UPDATE alembic_version SET version_num='0002' WHERE alembic_version.version_num = '0001';

COMMIT;

