CREATE TABLE IF NOT EXISTS users (
    id    SERIAL PRIMARY KEY,
    name  VARCHAR(100) NOT NULL,
    email VARCHAR(100) NOT NULL
);

CREATE TABLE IF NOT EXISTS workouts (
    id         SERIAL PRIMARY KEY,
    user_id    INTEGER NOT NULL,
    type       VARCHAR(50) NOT NULL,
    city       VARCHAR(100) NOT NULL,
    advice     VARCHAR(300),
    created_at TIMESTAMP DEFAULT NOW()
);
