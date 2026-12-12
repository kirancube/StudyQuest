CREATE TABLE users (
    id UUID PRIMARY KEY,
    email VARCHAR(254) NOT NULL,
    display_name VARCHAR(60) NOT NULL,
    password_hash VARCHAR(100) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT uq_users_email UNIQUE (email)
);

CREATE TABLE quests (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    title VARCHAR(120) NOT NULL,
    subject VARCHAR(80) NOT NULL,
    difficulty VARCHAR(16) NOT NULL,
    status VARCHAR(16) NOT NULL,
    xp_reward INTEGER NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    completed_at TIMESTAMPTZ,
    CONSTRAINT ck_quests_difficulty CHECK (difficulty IN ('FOCUS', 'CHALLENGE')),
    CONSTRAINT ck_quests_status CHECK (status IN ('ACTIVE', 'COMPLETED')),
    CONSTRAINT ck_quests_xp_reward CHECK (xp_reward > 0)
);

CREATE INDEX ix_quests_user_created_at ON quests (user_id, created_at DESC);
CREATE INDEX ix_quests_user_status ON quests (user_id, status);

CREATE TABLE xp_ledger (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    quest_id UUID NOT NULL REFERENCES quests (id) ON DELETE CASCADE,
    points INTEGER NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT uq_xp_ledger_quest UNIQUE (quest_id),
    CONSTRAINT ck_xp_ledger_points CHECK (points > 0)
);

CREATE INDEX ix_xp_ledger_user ON xp_ledger (user_id);
