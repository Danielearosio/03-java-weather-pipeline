package it.danielearosio.weather;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import it.danielearosio.weather.client.WeatherApi;
import it.danielearosio.weather.model.DailyObservation;

/** Test dell'intera applicazione (contesto Spring, REST, SQLite reale) con una fonte dati finta. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(WeatherApiIntegrationTest.FakeApiConfig.class)
class WeatherApiIntegrationTest {

    private static final Path DB = createTempDb();

    @TestConfiguration
    static class FakeApiConfig {
        @Bean
        @Primary
        WeatherApi fakeWeatherApi() {
            return (city, from, to) -> {
                List<DailyObservation> list = new ArrayList<>();
                for (LocalDate d = from; !d.isAfter(to); d = d.plusDays(1)) {
                    list.add(new DailyObservation(city.name(), d, 31.0, 18.0, 2.0));
                }
                return list;
            };
        }
    }

    @DynamicPropertySource
    static void database(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> "jdbc:sqlite:" + DB);
    }

    @Autowired
    MockMvc mvc;

    @Test
    void ingestThenQueryThroughTheRestApi() throws Exception {
        mvc.perform(post("/api/ingest").param("from", "2026-01-01").param("to", "2026-01-03"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.citiesLoaded").value(8))
                .andExpect(jsonPath("$.rowsSaved").value(24))
                .andExpect(jsonPath("$.failedCities").isEmpty());

        mvc.perform(get("/api/summary"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(8))
                .andExpect(jsonPath("$[0].days").value(3))
                .andExpect(jsonPath("$[0].hotDays").value(3));

        mvc.perform(get("/api/observations").param("city", "Milano"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[0].date").value("2026-01-01"));
    }

    @Test
    void invalidRangeReturnsBadRequest() throws Exception {
        mvc.perform(post("/api/ingest").param("from", "2026-02-01").param("to", "2026-01-01"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void listsConfiguredCities() throws Exception {
        mvc.perform(get("/api/cities"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(8))
                .andExpect(jsonPath("$[0].name").value("Milano"));
    }

    private static Path createTempDb() {
        try {
            return Files.createTempFile("weather-it", ".db");
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }
}
