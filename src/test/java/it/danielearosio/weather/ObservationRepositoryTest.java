package it.danielearosio.weather;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import it.danielearosio.weather.model.CitySummary;
import it.danielearosio.weather.model.DailyObservation;
import it.danielearosio.weather.repository.ObservationRepository;

class ObservationRepositoryTest {

    private static final LocalDate D1 = LocalDate.of(2025, 7, 1);
    private static final LocalDate D2 = LocalDate.of(2025, 7, 2);
    private static final LocalDate D3 = LocalDate.of(2025, 7, 3);

    private ObservationRepository repository;

    @BeforeEach
    void setUp(@TempDir Path dir) {
        repository = new ObservationRepository(TestDb.create(dir));
    }

    @Test
    void upsertIsIdempotentAndUpdatesExistingRows() {
        repository.upsertAll(List.of(new DailyObservation("Roma", D1, 30.0, 20.0, 0.0)));
        repository.upsertAll(List.of(new DailyObservation("Roma", D1, 31.5, 20.0, 0.0)));

        assertThat(repository.count()).isEqualTo(1);
        DailyObservation stored = repository.findByCity("Roma", D1, D1).get(0);
        assertThat(stored.tempMax()).isEqualTo(31.5);
    }

    @Test
    void storesMissingValuesAsNull() {
        repository.upsertAll(List.of(new DailyObservation("Roma", D1, null, 20.0, null)));

        DailyObservation stored = repository.findByCity("Roma", D1, D1).get(0);
        assertThat(stored.tempMax()).isNull();
        assertThat(stored.precipitationMm()).isNull();
        assertThat(stored.tempMin()).isEqualTo(20.0);
    }

    @Test
    void summaryCountsRainyAndHotDays() {
        repository.upsertAll(List.of(
                new DailyObservation("Roma", D1, 32.0, 21.0, 0.0),    // caldo, asciutto
                new DailyObservation("Roma", D2, 28.0, 19.0, 5.0),    // pioggia
                new DailyObservation("Roma", D3, 30.0, 20.0, 0.4)));  // caldo (>= 30), pioggia trascurabile (< 1 mm)

        List<CitySummary> summary = repository.summary(D1, D3);

        assertThat(summary).hasSize(1);
        CitySummary roma = summary.get(0);
        assertThat(roma.days()).isEqualTo(3);
        assertThat(roma.hotDays()).isEqualTo(2);
        assertThat(roma.rainyDays()).isEqualTo(1);
        assertThat(roma.totalPrecipitationMm()).isEqualTo(5.4);
        assertThat(roma.maxTemp()).isEqualTo(32.0);
        assertThat(roma.minTemp()).isEqualTo(19.0);
    }

    @Test
    void summaryRespectsDateRange() {
        repository.upsertAll(List.of(
                new DailyObservation("Roma", D1, 32.0, 21.0, 0.0),
                new DailyObservation("Roma", D3, 25.0, 15.0, 2.0)));

        List<CitySummary> summary = repository.summary(D2, D3);

        assertThat(summary.get(0).days()).isEqualTo(1);
        assertThat(summary.get(0).hotDays()).isZero();
    }
}
