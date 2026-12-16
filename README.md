# Pipeline di raccolta dati meteo (Java + Spring Boot)

Applicazione Java che scarica dati meteo giornalieri da un'API pubblica, li valida, li salva in un database e li espone tramite API REST. È la parte "ingegneria dei dati" del portfolio: mostra come i dati nascono e arrivano pronti per l'analisi.

- **Fonte dati**: [Open-Meteo Historical API](https://open-meteo.com/en/docs/historical-weather-api), gratuita e senza chiave.
- **Dati**: temperatura massima e minima e precipitazioni giornaliere per 8 città italiane (configurabili in `application.yml`).
- **Stack**: Java 21, Spring Boot 3.5, `RestClient`, `JdbcTemplate`, SQLite, JUnit 5.

> **Stato di verifica.** Il codice è stato scritto con test automatici (14 test), ma **non l'ho potuto compilare né eseguire** nell'ambiente in cui l'ho preparato, perché non aveva accesso a Maven Central. Il primo passo da fare è lanciare `mvn test` sul tuo computer: se qualcosa non compila o un test fallisce, correggerlo fa parte del progetto (e racconta bene come lavori).

## Come funziona

```
Open-Meteo API --> OpenMeteoClient --> OpenMeteoParser --> IngestionService --> ObservationRepository --> SQLite
                                                                  ^                       |
                                                     POST /api/ingest              GET /api/summary
                                                     (o job pianificato)           GET /api/observations
```

Scelte di progetto da raccontare nei colloqui:

- **Caricamento idempotente.** La chiave primaria è `(city, obs_date)` e l'inserimento è un `INSERT ... ON CONFLICT DO UPDATE`: rilanciare la pipeline sullo stesso periodo non crea duplicati.
- **Valori mancanti = `NULL`.** Se l'API restituisce `null`, il dato resta `NULL` nel database: non lo trasformo in uno zero, che falserebbe medie e totali.
- **Una città che fallisce non blocca le altre.** L'esito indica quali città sono andate male (`failedCities`).
- **Fonte dati sostituibile.** `WeatherApi` è un'interfaccia: nei test uso un finto client e non chiamo mai la rete.
- **Ritardo dell'archivio.** L'archivio ha qualche giorno di ritardo, quindi la pipeline rifiuta date troppo recenti con un errore chiaro invece di salvare dati incompleti.

## Come eseguirlo

Servono Java 21 e Maven.

```bash
mvn test                      # esegue i test (nessuna chiamata di rete)
mvn spring-boot:run           # avvia l'applicazione su http://localhost:8080
```

Poi, da un altro terminale:

```bash
# scarica l'ultimo anno disponibile per tutte le città
curl -X POST "http://localhost:8080/api/ingest"

# oppure un periodo preciso
curl -X POST "http://localhost:8080/api/ingest?from=2025-06-01&to=2025-08-31"

# statistiche per città: temperatura media, giorni di pioggia, giorni caldi (>= 30 °C)
curl "http://localhost:8080/api/summary?from=2025-06-01&to=2025-08-31"

# serie giornaliera di una città
curl "http://localhost:8080/api/observations?city=Milano&from=2025-07-01&to=2025-07-31"
```

I dati finiscono nel file `weather.db`. Per caricare i dati all'avvio imposta `weather.ingest-on-startup: true`; per un aggiornamento giornaliero imposta `weather.refresh-cron: "0 30 6 * * *"`.

## Analizzare i dati

Il database è un normale file SQLite, quindi si apre da Python, da DBeaver o da Power BI (con il driver ODBC di SQLite):

```python
import sqlite3
import pandas as pd

df = pd.read_sql_query("SELECT * FROM daily_weather", sqlite3.connect("weather.db"), parse_dates=["obs_date"])
print(df.groupby("city")["temp_max"].mean().sort_values(ascending=False))
```

## Test

| Classe | Cosa verifica |
|---|---|
| `OpenMeteoParserTest` | lettura del JSON, valori mancanti, errori dell'API, JSON non valido |
| `ObservationRepositoryTest` | upsert senza duplicati, `NULL`, conteggio giorni di pioggia e caldi, filtro per date |
| `IngestionServiceTest` | città fallita non blocca le altre, nessun duplicato, intervalli di date, controllo sulle date |
| `WeatherApiIntegrationTest` | applicazione intera: carico dati e li leggo via REST, con una fonte finta |

## Idee per migliorarlo

- Aggiungere nuove variabili (vento, umidità) e un controllo di qualità dei dati (temperature fuori scala, giorni mancanti).
- Passare da SQLite a PostgreSQL con Docker Compose.
- Aggiungere retry con attesa crescente alle chiamate all'API.
- Costruire una dashboard (Streamlit o Power BI) sopra i dati raccolti: è il collegamento con gli altri progetti del portfolio.
