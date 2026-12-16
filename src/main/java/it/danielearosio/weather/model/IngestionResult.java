package it.danielearosio.weather.model;

import java.time.LocalDate;
import java.util.List;

public record IngestionResult(
        LocalDate from,
        LocalDate to,
        int citiesLoaded,
        int rowsSaved,
        List<String> failedCities) {
}
