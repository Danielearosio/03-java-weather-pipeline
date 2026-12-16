package it.danielearosio.weather.client;

import java.time.LocalDate;
import java.util.List;

import it.danielearosio.weather.model.City;
import it.danielearosio.weather.model.DailyObservation;

/** Fonte dei dati meteo. Un'interfaccia permette di sostituirla con un finto client nei test. */
public interface WeatherApi {

    List<DailyObservation> fetchDaily(City city, LocalDate from, LocalDate to);
}
