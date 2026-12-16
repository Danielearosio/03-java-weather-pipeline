-- Una riga per citta' e per giorno. La chiave primaria rende il caricamento idempotente:
-- rilanciare la pipeline sullo stesso periodo aggiorna le righe, non le duplica.
CREATE TABLE IF NOT EXISTS daily_weather (
    city             TEXT NOT NULL,
    obs_date         TEXT NOT NULL,                  -- formato YYYY-MM-DD
    temp_max         REAL,                           -- gradi Celsius
    temp_min         REAL,                           -- gradi Celsius
    precipitation_mm REAL,                           -- millimetri nelle 24 ore
    ingested_at      TEXT NOT NULL DEFAULT (datetime('now')),
    PRIMARY KEY (city, obs_date)
);

CREATE INDEX IF NOT EXISTS idx_daily_weather_date ON daily_weather (obs_date);
