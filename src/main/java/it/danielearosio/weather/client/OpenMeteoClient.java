package it.danielearosio.weather.client;

import java.time.LocalDate;
import java.util.List;

import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import it.danielearosio.weather.WeatherProperties;
import it.danielearosio.weather.model.City;
import it.danielearosio.weather.model.DailyObservation;

/** Client dell'API storica gratuita di Open-Meteo (nessuna chiave richiesta). */
@Component
public class OpenMeteoClient implements WeatherApi {

    private final RestClient rest;
    private final OpenMeteoParser parser;

    public OpenMeteoClient(WeatherProperties properties, OpenMeteoParser parser) {
        this.rest = RestClient.builder().baseUrl(properties.apiBaseUrl()).build();
        this.parser = parser;
    }

    @Override
    public List<DailyObservation> fetchDaily(City city, LocalDate from, LocalDate to) {
        try {
            String body = rest.get()
                    .uri(uri -> uri.path("/v1/archive")
                            .queryParam("latitude", city.latitude())
                            .queryParam("longitude", city.longitude())
                            .queryParam("start_date", from)
                            .queryParam("end_date", to)
                            .queryParam("daily", "temperature_2m_max,temperature_2m_min,precipitation_sum")
                            .queryParam("timezone", "Europe/Rome")
                            .build())
                    .retrieve()
                    .body(String.class);
            return parser.parse(city, body);
        } catch (RestClientException e) {
            throw new WeatherApiException("Chiamata fallita per " + city.name() + ": " + e.getMessage(), e);
        }
    }
}
