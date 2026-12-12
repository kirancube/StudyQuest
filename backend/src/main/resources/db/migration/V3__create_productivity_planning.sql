CREATE TABLE timetable_entries (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    semester_subject_id UUID REFERENCES semester_subjects (id) ON DELETE SET NULL,
    title VARCHAR(120) NOT NULL,
    location VARCHAR(120),
    day_of_week VARCHAR(9) NOT NULL,
    start_time TIME NOT NULL,
    end_time TIME NOT NULL,
    active_from DATE NOT NULL,
    active_until DATE NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT ck_timetable_entries_weekday CHECK (day_of_week IN ('MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY', 'FRIDAY', 'SATURDAY', 'SUNDAY')),
    CONSTRAINT ck_timetable_entries_times CHECK (end_time > start_time),
    CONSTRAINT ck_timetable_entries_dates CHECK (active_until >= active_from)
);

CREATE INDEX ix_timetable_entries_user_weekday ON timetable_entries (user_id, day_of_week, start_time);
CREATE INDEX ix_timetable_entries_active_dates ON timetable_entries (user_id, active_from, active_until);

CREATE TABLE calendar_events (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    semester_subject_id UUID REFERENCES semester_subjects (id) ON DELETE SET NULL,
    title VARCHAR(140) NOT NULL,
    details VARCHAR(2000),
    event_type VARCHAR(20) NOT NULL,
    starts_at TIMESTAMPTZ NOT NULL,
    ends_at TIMESTAMPTZ NOT NULL,
    reminder_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT ck_calendar_events_type CHECK (event_type IN ('EXAM', 'ASSIGNMENT', 'PROJECT', 'STUDY_SESSION', 'OTHER')),
    CONSTRAINT ck_calendar_events_times CHECK (ends_at > starts_at),
    CONSTRAINT ck_calendar_events_reminder CHECK (reminder_at IS NULL OR reminder_at <= starts_at)
);

CREATE INDEX ix_calendar_events_user_time ON calendar_events (user_id, starts_at, ends_at);
CREATE INDEX ix_calendar_events_user_reminder ON calendar_events (user_id, reminder_at) WHERE reminder_at IS NOT NULL;

CREATE TABLE study_tasks (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    semester_subject_id UUID REFERENCES semester_subjects (id) ON DELETE SET NULL,
    title VARCHAR(140) NOT NULL,
    details VARCHAR(2000),
    due_at TIMESTAMPTZ NOT NULL,
    reminder_at TIMESTAMPTZ,
    status VARCHAR(16) NOT NULL DEFAULT 'OPEN',
    created_at TIMESTAMPTZ NOT NULL,
    completed_at TIMESTAMPTZ,
    CONSTRAINT ck_study_tasks_status CHECK (status IN ('OPEN', 'COMPLETED')),
    CONSTRAINT ck_study_tasks_reminder CHECK (reminder_at IS NULL OR reminder_at <= due_at),
    CONSTRAINT ck_study_tasks_completion CHECK (
        (status = 'OPEN' AND completed_at IS NULL)
        OR (status = 'COMPLETED' AND completed_at IS NOT NULL)
    )
);

CREATE INDEX ix_study_tasks_user_due ON study_tasks (user_id, due_at);
CREATE INDEX ix_study_tasks_user_reminder ON study_tasks (user_id, reminder_at) WHERE reminder_at IS NOT NULL;
