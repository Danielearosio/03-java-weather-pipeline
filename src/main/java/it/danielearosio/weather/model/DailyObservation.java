package it.danielearosio.weather.model;

import java.time.LocalDate;

/** Osservazione giornaliera per una citta'. I valori mancanti restano null. */
public record DailyObservation(
        String city,
        LocalDate date,
        Double tempMax,
        Double tempMin,
        Double precipitationMm) {
}
