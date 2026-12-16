package it.danielearosio.weather;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import it.danielearosio.weather.client.WeatherApi;
import it.danielearosio.weather.client.WeatherApiException;
import it.danielearosio.weather.model.City;
import it.danielearosio.weather.model.DailyObservation;
import it.danielearosio.weather.model.IngestionResult;
import it.danielearosio.weather.repository.ObservationRepository;
import it.danielearosio.weather.service.IngestionService;

class IngestionServiceTest {

    // "oggi" e' fisso al 15 dicembre 2026: con 7 giorni di ritardo l'ultimo dato disponibile e' l'8 dicembre
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-15T10:00:00Z"), ZoneId.of("Europe/Rome"));

    private final City milano = new City("Milano", 45.46, 9.19);
    private final City roma = new City("Roma", 41.90, 12.50);
    private final City napoli = new City("Napoli", 40.85, 14.27);

    private ObservationRepository repository;
    private IngestionService service;

    /** Finto client: restituisce un'osservazione per giorno, e fallisce per Roma. */
    private final WeatherApi fakeApi = (city, from, to) -> {
        if (city.name().equals("Roma")) {
            throw new WeatherApiException("servizio non raggiungibile");
        }
        List<DailyObservation> list = new ArrayList<>();
        for (LocalDate d = from; !d.isAfter(to); d = d.plusDays(1)) {
            list.add(new DailyObservation(city.name(), d, 20.0, 10.0, 0.0));
        }
        return list;
    };

    @BeforeEach
    void setUp(@TempDir Path dir) {
        repository = new ObservationRepository(TestDb.create(dir));
        WeatherProperties properties = new WeatherProperties("http://unused", List.of(milano, roma, napoli), false, 14, 7);
        service = new IngestionService(fakeApi, repository, properties, CLOCK);
    }

    @Test
    void loadsAvailableCitiesAndReportsTheFailedOnes() {
        IngestionResult result = service.ingest(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 10));

        assertThat(result.citiesLoaded()).isEqualTo(2);
        assertThat(result.rowsSaved()).isEqualTo(20);
        assertThat(result.failedCities()).containsExactly("Roma");
        assertThat(repository.count()).isEqualTo(20);
    }

    @Test
    void runningTwiceDoesNotCreateDuplicates() {
        service.ingest(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 10));
        service.ingest(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 10));

        assertThat(repository.count()).isEqualTo(20);
    }

    @Test
    void lastYearEndsOnTheLatestAvailableDayAndSpans365Days() {
        IngestionResult result = service.ingestLastYear();

        assertThat(result.to()).isEqualTo(LocalDate.of(2026, 12, 8));
        assertThat(result.from()).isEqualTo(LocalDate.of(2025, 12, 9));
        assertThat(result.rowsSaved()).isEqualTo(2 * 365);
    }

    @Test
    void latestRefreshCoversTheConfiguredNumberOfDays() {
        IngestionResult result = service.ingestLatest();

        assertThat(result.to()).isEqualTo(LocalDate.of(2026, 12, 8));
        assertThat(result.from()).isEqualTo(LocalDate.of(2026, 11, 25));   // 14 giorni compresi gli estremi
    }

    @Test
    void rejectsInvertedRange() {
        assertThatThrownBy(() -> service.ingest(LocalDate.of(2026, 2, 1), LocalDate.of(2026, 1, 1)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rejectsDatesBeyondTheArchive() {
        assertThatThrownBy(() -> service.ingest(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 14)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("2026-12-08");
    }
}
