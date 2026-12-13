CREATE TABLE assessments (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    semester_subject_id UUID NOT NULL REFERENCES semester_subjects (id) ON DELETE CASCADE,
    title VARCHAR(140) NOT NULL,
    assessment_type VARCHAR(16) NOT NULL,
    duration_minutes INTEGER NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT ck_assessments_type CHECK (assessment_type IN ('QUIZ', 'CAT1', 'CAT2', 'FAT', 'MOCK')),
    CONSTRAINT ck_assessments_duration CHECK (duration_minutes BETWEEN 1 AND 180)
);

CREATE INDEX ix_assessments_user_created ON assessments (user_id, created_at DESC);
CREATE INDEX ix_assessments_subject_created ON assessments (semester_subject_id, created_at DESC);

CREATE TABLE assessment_questions (
    id UUID PRIMARY KEY,
    assessment_id UUID NOT NULL REFERENCES assessments (id) ON DELETE CASCADE,
    prompt VARCHAR(1000) NOT NULL,
    sort_order INTEGER NOT NULL,
    points INTEGER NOT NULL,
    CONSTRAINT uq_assessment_questions_order UNIQUE (assessment_id, sort_order),
    CONSTRAINT ck_assessment_questions_order CHECK (sort_order > 0),
    CONSTRAINT ck_assessment_questions_points CHECK (points BETWEEN 1 AND 100)
);

CREATE TABLE assessment_options (
    id UUID PRIMARY KEY,
    question_id UUID NOT NULL REFERENCES assessment_questions (id) ON DELETE CASCADE,
    option_text VARCHAR(500) NOT NULL,
    sort_order INTEGER NOT NULL,
    is_correct BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT uq_assessment_options_order UNIQUE (question_id, sort_order),
    CONSTRAINT uq_assessment_options_id_question UNIQUE (id, question_id),
    CONSTRAINT ck_assessment_options_order CHECK (sort_order > 0)
);

CREATE UNIQUE INDEX uq_assessment_options_one_correct
    ON assessment_options (question_id)
    WHERE is_correct;

CREATE TABLE exam_attempts (
    id UUID PRIMARY KEY,
    assessment_id UUID NOT NULL REFERENCES assessments (id) ON DELETE CASCADE,
    user_id UUID NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    started_at TIMESTAMPTZ NOT NULL,
    expires_at TIMESTAMPTZ NOT NULL,
    finished_at TIMESTAMPTZ,
    status VARCHAR(16) NOT NULL,
    earned_points INTEGER NOT NULL DEFAULT 0,
    max_points INTEGER NOT NULL,
    CONSTRAINT ck_exam_attempts_status CHECK (status IN ('IN_PROGRESS', 'SUBMITTED', 'TIMED_OUT')),
    CONSTRAINT ck_exam_attempts_points CHECK (earned_points >= 0 AND max_points > 0 AND earned_points <= max_points),
    CONSTRAINT ck_exam_attempts_finish CHECK (
        (status = 'IN_PROGRESS' AND finished_at IS NULL)
        OR (status IN ('SUBMITTED', 'TIMED_OUT') AND finished_at IS NOT NULL)
    ),
    CONSTRAINT ck_exam_attempts_dates CHECK (expires_at > started_at)
);

CREATE INDEX ix_exam_attempts_user_assessment ON exam_attempts (user_id, assessment_id, started_at DESC);

CREATE TABLE exam_answers (
    id UUID PRIMARY KEY,
    attempt_id UUID NOT NULL REFERENCES exam_attempts (id) ON DELETE CASCADE,
    question_id UUID NOT NULL REFERENCES assessment_questions (id) ON DELETE CASCADE,
    selected_option_id UUID,
    is_correct BOOLEAN NOT NULL,
    points_awarded INTEGER NOT NULL DEFAULT 0,
    CONSTRAINT uq_exam_answers_attempt_question UNIQUE (attempt_id, question_id),
    CONSTRAINT fk_exam_answers_selected_option FOREIGN KEY (selected_option_id, question_id)
        REFERENCES assessment_options (id, question_id),
    CONSTRAINT ck_exam_answers_points CHECK (points_awarded >= 0)
);
