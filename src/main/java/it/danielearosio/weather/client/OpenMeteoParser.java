package it.danielearosio.weather.client;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Component;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import it.danielearosio.weather.model.City;
import it.danielearosio.weather.model.DailyObservation;

/**
 * Trasforma la risposta JSON di Open-Meteo in oggetti Java. Formato atteso:
 * {"daily": {"time": [...], "temperature_2m_max": [...], "temperature_2m_min": [...], "precipitation_sum": [...]}}
 */
@Component
public class OpenMeteoParser {

    private final ObjectMapper mapper;

    public OpenMeteoParser(ObjectMapper mapper) {
        this.mapper = mapper;
    }

    public List<DailyObservation> parse(City city, String json) {
        JsonNode root;
        try {
            root = mapper.readTree(json);
        } catch (JsonProcessingException e) {
            throw new WeatherApiException("Risposta non valida per " + city.name(), e);
        }
        if (root.path("error").asBoolean(false)) {
            throw new WeatherApiException("Errore dell'API per " + city.name() + ": " + root.path("reason").asText("sconosciuto"));
        }
        JsonNode daily = root.path("daily");
        JsonNode time = daily.path("time");
        if (!time.isArray()) {
            throw new WeatherApiException("La risposta per " + city.name() + " non contiene dati giornalieri");
        }
        List<DailyObservation> result = new ArrayList<>(time.size());
        for (int i = 0; i < time.size(); i++) {
            result.add(new DailyObservation(
                    city.name(),
                    LocalDate.parse(time.get(i).asText()),
                    number(daily.path("temperature_2m_max"), i),
                    number(daily.path("temperature_2m_min"), i),
                    number(daily.path("precipitation_sum"), i)));
        }
        return result;
    }

    /** L'API usa null per i valori mancanti: li conserviamo come null invece di inventare uno zero. */
    private static Double number(JsonNode array, int index) {
        JsonNode value = array.path(index);
        return value.isNumber() ? value.doubleValue() : null;
    }
}
