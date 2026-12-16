package it.danielearosio.weather.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import it.danielearosio.weather.WeatherProperties;

/** Caricamento all'avvio (opzionale) e aggiornamento periodico (disattivato finche' non si imposta weather.refresh-cron). */
@Component
public class IngestionJobs implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(IngestionJobs.class);

    private final IngestionService service;
    private final WeatherProperties properties;

    public IngestionJobs(IngestionService service, WeatherProperties properties) {
        this.service = service;
        this.properties = properties;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (properties.ingestOnStartup()) {
            log.info("Caricamento iniziale: {}", service.ingestLastYear());
        }
    }

    /** Il valore "-" disattiva il job: e' il comportamento predefinito. */
    @Scheduled(cron = "${weather.refresh-cron:-}")
    public void refresh() {
        log.info("Aggiornamento periodico: {}", service.ingestLatest());
    }
}
