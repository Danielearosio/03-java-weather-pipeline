package it.danielearosio.weather.service;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import it.danielearosio.weather.WeatherProperties;
import it.danielearosio.weather.client.WeatherApi;
import it.danielearosio.weather.client.WeatherApiException;
import it.danielearosio.weather.model.City;
import it.danielearosio.weather.model.DailyObservation;
import it.danielearosio.weather.model.IngestionResult;
import it.danielearosio.weather.repository.ObservationRepository;

/** Orchestra la pipeline: per ogni citta' scarica, valida e salva. Una citta' che fallisce non blocca le altre. */
@Service
public class IngestionService {

    private static final Logger log = LoggerFactory.getLogger(IngestionService.class);

    private final WeatherApi api;
    private final ObservationRepository repository;
    private final WeatherProperties properties;
    private final Clock clock;

    public IngestionService(WeatherApi api, ObservationRepository repository, WeatherProperties properties, Clock clock) {
        this.api = api;
        this.repository = repository;
        this.properties = properties;
        this.clock = clock;
    }

    public IngestionResult ingest(LocalDate from, LocalDate to) {
        LocalDate latestAvailable = latestAvailableDate();
        if (from.isAfter(to)) {
            throw new IllegalArgumentException("La data di inizio (" + from + ") e' dopo quella di fine (" + to + ")");
        }
        if (to.isAfter(latestAvailable)) {
            throw new IllegalArgumentException("L'archivio contiene dati fino al " + latestAvailable
                    + " (ritardo di " + properties.archiveLagDays() + " giorni)");
        }

        int citiesLoaded = 0;
        int rows = 0;
        List<String> failed = new ArrayList<>();
        for (City city : properties.cities()) {
            try {
                List<DailyObservation> observations = api.fetchDaily(city, from, to);
                rows += repository.upsertAll(observations);
                citiesLoaded++;
                log.info("{}: {} giorni salvati ({} - {})", city.name(), observations.size(), from, to);
            } catch (WeatherApiException e) {
                log.warn("{}: caricamento fallito - {}", city.name(), e.getMessage());
                failed.add(city.name());
            }
        }
        return new IngestionResult(from, to, citiesLoaded, rows, failed);
    }

    /** Ultimo anno disponibile (365 giorni che finiscono all'ultima data in archivio). */
    public IngestionResult ingestLastYear() {
        LocalDate to = latestAvailableDate();
        return ingest(to.minusDays(364), to);
    }

    /** Ricarica gli ultimi giorni: l'archivio corregge a posteriori i dati recenti. */
    public IngestionResult ingestLatest() {
        LocalDate to = latestAvailableDate();
        return ingest(to.minusDays(properties.refreshDays() - 1L), to);
    }

    public LocalDate latestAvailableDate() {
        return LocalDate.now(clock).minusDays(properties.archiveLagDays());
    }
}
