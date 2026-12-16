package it.danielearosio.weather;

import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import it.danielearosio.weather.model.City;

/** Impostazioni lette da application.yml (prefisso "weather"). */
@ConfigurationProperties(prefix = "weather")
public record WeatherProperties(
        @DefaultValue("https://archive-api.open-meteo.com") String apiBaseUrl,
        @DefaultValue List<City> cities,
        @DefaultValue("false") boolean ingestOnStartup,
        @DefaultValue("14") int refreshDays,
        @DefaultValue("7") int archiveLagDays) {
}
