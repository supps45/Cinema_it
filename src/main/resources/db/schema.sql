CREATE TABLE IF NOT EXISTS halls (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    name TEXT NOT NULL CHECK (length(name) <= 200 AND instr(name, char(0)) = 0)
);

CREATE TABLE IF NOT EXISTS films (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    type TEXT NOT NULL,
    title TEXT NOT NULL CHECK (length(title) <= 200 AND instr(title, char(0)) = 0),
    duration_minutes INTEGER NOT NULL
);

CREATE TABLE IF NOT EXISTS feature_films (
    film_id INTEGER PRIMARY KEY REFERENCES films (id) ON DELETE CASCADE,
    genre TEXT NOT NULL CHECK (length(genre) <= 100 AND instr(genre, char(0)) = 0),
    age_rating INTEGER NOT NULL
);

CREATE TABLE IF NOT EXISTS documentary_films (
    film_id INTEGER PRIMARY KEY REFERENCES films (id) ON DELETE CASCADE,
    topic TEXT NOT NULL CHECK (length(topic) <= 200 AND instr(topic, char(0)) = 0),
    release_year INTEGER NOT NULL
);

CREATE TABLE IF NOT EXISTS short_films (
    film_id INTEGER PRIMARY KEY REFERENCES films (id) ON DELETE CASCADE,
    rating NUMERIC(5, 2) NOT NULL CHECK (rating >= 0 AND rating <= 999.99)
);

CREATE TABLE IF NOT EXISTS screenings (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    starts_at TEXT NOT NULL,
    ticket_price NUMERIC(12, 2) NOT NULL CHECK (ticket_price >= 0 AND ticket_price <= 9999999999.99),
    hall_id INTEGER NOT NULL REFERENCES halls (id),
    film_id INTEGER NOT NULL REFERENCES films (id)
);

CREATE INDEX IF NOT EXISTS idx_screenings_hall_id ON screenings (hall_id);
CREATE INDEX IF NOT EXISTS idx_screenings_film_id ON screenings (film_id);
