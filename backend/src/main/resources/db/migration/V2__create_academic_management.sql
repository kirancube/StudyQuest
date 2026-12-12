CREATE TABLE academic_years (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    name VARCHAR(80) NOT NULL,
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT uq_academic_years_user_name UNIQUE (user_id, name),
    CONSTRAINT ck_academic_years_dates CHECK (end_date > start_date)
);

CREATE INDEX ix_academic_years_user_dates ON academic_years (user_id, start_date DESC);

CREATE TABLE semesters (
    id UUID PRIMARY KEY,
    academic_year_id UUID NOT NULL REFERENCES academic_years (id) ON DELETE CASCADE,
    name VARCHAR(80) NOT NULL,
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT uq_semesters_year_name UNIQUE (academic_year_id, name),
    CONSTRAINT ck_semesters_dates CHECK (end_date > start_date)
);

CREATE INDEX ix_semesters_year_dates ON semesters (academic_year_id, start_date);

CREATE TABLE subjects (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    name VARCHAR(100) NOT NULL,
    code VARCHAR(24),
    color VARCHAR(7) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT uq_subjects_user_name UNIQUE (user_id, name)
);

CREATE TABLE semester_subjects (
    id UUID PRIMARY KEY,
    semester_id UUID NOT NULL REFERENCES semesters (id) ON DELETE CASCADE,
    subject_id UUID NOT NULL REFERENCES subjects (id) ON DELETE CASCADE,
    created_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT uq_semester_subjects UNIQUE (semester_id, subject_id)
);

CREATE INDEX ix_semester_subjects_semester ON semester_subjects (semester_id);

CREATE TABLE syllabus_topics (
    id UUID PRIMARY KEY,
    semester_subject_id UUID NOT NULL REFERENCES semester_subjects (id) ON DELETE CASCADE,
    title VARCHAR(140) NOT NULL,
    sort_order INTEGER NOT NULL,
    completed BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL,
    completed_at TIMESTAMPTZ,
    CONSTRAINT ck_syllabus_topics_sort_order CHECK (sort_order > 0)
);

CREATE INDEX ix_syllabus_topics_subject_order ON syllabus_topics (semester_subject_id, sort_order);

CREATE TABLE materials (
    id UUID PRIMARY KEY,
    semester_subject_id UUID NOT NULL REFERENCES semester_subjects (id) ON DELETE CASCADE,
    title VARCHAR(140) NOT NULL,
    resource_url VARCHAR(2048) NOT NULL,
    resource_type VARCHAR(20) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT ck_materials_resource_type CHECK (resource_type IN ('NOTES', 'SLIDES', 'VIDEO', 'LINK', 'OTHER'))
);

CREATE INDEX ix_materials_subject_created ON materials (semester_subject_id, created_at DESC);
