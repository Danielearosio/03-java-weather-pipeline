package it.danielearosio.weather.repository;

import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDate;
import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import it.danielearosio.weather.model.CitySummary;
import it.danielearosio.weather.model.DailyObservation;

@Repository
public class ObservationRepository {

    private static final String UPSERT = """
            INSERT INTO daily_weather (city, obs_date, temp_max, temp_min, precipitation_mm)
            VALUES (?, ?, ?, ?, ?)
            ON CONFLICT (city, obs_date) DO UPDATE SET
                temp_max = excluded.temp_max,
                temp_min = excluded.temp_min,
                precipitation_mm = excluded.precipitation_mm,
                ingested_at = datetime('now')
            """;

    private static final String SUMMARY = """
            SELECT city,
                   COUNT(*)                                              AS days,
                   ROUND(AVG((temp_max + temp_min) / 2.0), 1)            AS avg_temp,
                   ROUND(MAX(temp_max), 1)                               AS max_temp,
                   ROUND(MIN(temp_min), 1)                               AS min_temp,
                   ROUND(COALESCE(SUM(precipitation_mm), 0), 1)          AS total_precipitation_mm,
                   SUM(CASE WHEN precipitation_mm >= 1 THEN 1 ELSE 0 END) AS rainy_days,
                   SUM(CASE WHEN temp_max >= 30 THEN 1 ELSE 0 END)       AS hot_days
            FROM daily_weather
            WHERE obs_date BETWEEN ? AND ?
            GROUP BY city
            ORDER BY avg_temp DESC
            """;

    private final JdbcTemplate jdbc;

    public ObservationRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** Inserisce o aggiorna le osservazioni: puo' essere rilanciato senza creare duplicati. */
    public int upsertAll(List<DailyObservation> observations) {
        if (observations.isEmpty()) {
            return 0;
        }
        jdbc.batchUpdate(UPSERT, observations, 500, (ps, o) -> {
            ps.setString(1, o.city());
            ps.setString(2, o.date().toString());
            setNullableDouble(ps, 3, o.tempMax());
            setNullableDouble(ps, 4, o.tempMin());
            setNullableDouble(ps, 5, o.precipitationMm());
        });
        return observations.size();
    }

    public List<DailyObservation> findByCity(String city, LocalDate from, LocalDate to) {
        return jdbc.query("""
                SELECT city, obs_date, temp_max, temp_min, precipitation_mm
                FROM daily_weather
                WHERE city = ? AND obs_date BETWEEN ? AND ?
                ORDER BY obs_date
                """,
                (rs, i) -> new DailyObservation(
                        rs.getString("city"),
                        LocalDate.parse(rs.getString("obs_date")),
                        nullableDouble(rs, "temp_max"),
                        nullableDouble(rs, "temp_min"),
                        nullableDouble(rs, "precipitation_mm")),
                city, from.toString(), to.toString());
    }

    public List<CitySummary> summary(LocalDate from, LocalDate to) {
        return jdbc.query(SUMMARY,
                (rs, i) -> new CitySummary(
                        rs.getString("city"),
                        rs.getInt("days"),
                        rs.getDouble("avg_temp"),
                        rs.getDouble("max_temp"),
                        rs.getDouble("min_temp"),
                        rs.getDouble("total_precipitation_mm"),
                        rs.getInt("rainy_days"),
                        rs.getInt("hot_days")),
                from.toString(), to.toString());
    }

    public long count() {
        Long n = jdbc.queryForObject("SELECT COUNT(*) FROM daily_weather", Long.class);
        return n == null ? 0 : n;
    }

    private static void setNullableDouble(PreparedStatement ps, int index, Double value) throws SQLException {
        if (value == null) {
            ps.setNull(index, Types.REAL);
        } else {
            ps.setDouble(index, value);
        }
    }

    private static Double nullableDouble(java.sql.ResultSet rs, String column) throws SQLException {
        double value = rs.getDouble(column);
        return rs.wasNull() ? null : value;
    }
}
