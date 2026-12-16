package it.danielearosio.weather;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;

import com.fasterxml.jackson.databind.ObjectMapper;

import it.danielearosio.weather.client.OpenMeteoParser;
import it.danielearosio.weather.client.WeatherApiException;
import it.danielearosio.weather.model.City;
import it.danielearosio.weather.model.DailyObservation;

class OpenMeteoParserTest {

    private final OpenMeteoParser parser = new OpenMeteoParser(new ObjectMapper());
    private final City milano = new City("Milano", 45.4642, 9.19);

    @Test
    void parsesDailyValues() throws IOException {
        String json = new ClassPathResource("open-meteo-sample.json").getContentAsString(StandardCharsets.UTF_8);

        List<DailyObservation> result = parser.parse(milano, json);

        assertThat(result).hasSize(3);
        assertThat(result.get(0).city()).isEqualTo("Milano");
        assertThat(result.get(0).date()).isEqualTo(LocalDate.of(2025, 1, 1));
        assertThat(result.get(0).tempMax()).isEqualTo(6.4);
        assertThat(result.get(0).tempMin()).isEqualTo(-0.5);
        assertThat(result.get(2).precipitationMm()).isEqualTo(12.5);
    }

    @Test
    void keepsMissingValuesAsNullInsteadOfZero() throws IOException {
        String json = new ClassPathResource("open-meteo-sample.json").getContentAsString(StandardCharsets.UTF_8);

        List<DailyObservation> result = parser.parse(milano, json);

        assertThat(result.get(2).tempMax()).isNull();
    }

    @Test
    void failsOnApiError() {
        String json = "{\"error\": true, \"reason\": \"Data fuori intervallo\"}";

        assertThatThrownBy(() -> parser.parse(milano, json))
                .isInstanceOf(WeatherApiException.class)
                .hasMessageContaining("Data fuori intervallo");
    }

    @Test
    void failsWhenDailyDataIsMissing() {
        assertThatThrownBy(() -> parser.parse(milano, "{\"latitude\": 1}"))
                .isInstanceOf(WeatherApiException.class)
                .hasMessageContaining("dati giornalieri");
    }

    @Test
    void failsOnInvalidJson() {
        assertThatThrownBy(() -> parser.parse(milano, "non e' json"))
                .isInstanceOf(WeatherApiException.class);
    }
}
