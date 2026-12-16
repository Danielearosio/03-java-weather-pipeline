package it.danielearosio.weather.model;

/** Statistiche aggregate per citta': giorni di pioggia (>= 1 mm) e giorni caldi (massima >= 30 gradi). */
public record CitySummary(
        String city,
        int days,
        double avgTemp,
        double maxTemp,
        double minTemp,
        double totalPrecipitationMm,
        int rainyDays,
        int hotDays) {
}
