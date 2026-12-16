package it.danielearosio.weather.web;

import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import it.danielearosio.weather.WeatherProperties;
import it.danielearosio.weather.model.City;
import it.danielearosio.weather.model.CitySummary;
import it.danielearosio.weather.model.DailyObservation;
import it.danielearosio.weather.model.IngestionResult;
import it.danielearosio.weather.repository.ObservationRepository;
import it.danielearosio.weather.service.IngestionService;

@RestController
@RequestMapping("/api")
public class WeatherController {

    private final IngestionService ingestion;
    private final ObservationRepository repository;
    private final WeatherProperties properties;

    public WeatherController(IngestionService ingestion, ObservationRepository repository, WeatherProperties properties) {
        this.ingestion = ingestion;
        this.repository = repository;
        this.properties = properties;
    }

    /** Avvia il caricamento. Senza parametri scarica l'ultimo anno disponibile. */
    @PostMapping("/ingest")
    public IngestionResult ingest(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        if (from == null && to == null) {
            return ingestion.ingestLastYear();
        }
        if (from == null || to == null) {
            throw new IllegalArgumentException("Indica sia 'from' sia 'to', oppure nessuno dei due");
        }
        return ingestion.ingest(from, to);
    }

    @GetMapping("/cities")
    public List<City> cities() {
        return properties.cities();
    }

    @GetMapping("/summary")
    public List<CitySummary> summary(
            @RequestParam(defaultValue = "1900-01-01") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(defaultValue = "2999-12-31") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return repository.summary(from, to);
    }

    @GetMapping("/observations")
    public List<DailyObservation> observations(
            @RequestParam String city,
            @RequestParam(defaultValue = "1900-01-01") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(defaultValue = "2999-12-31") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return repository.findByCity(city, from, to);
    }
}
