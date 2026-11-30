# Project description

This project is a microservice to convert money amounts between different currencies.
It will receive a From currency a To currency and a list of amounts to be converted.
The result will be a map of pairs (from, to) containing the converted (to) values for
each source (from).

The conversion rates will be saved in a conversion_rates table:
| from | to | rate | rate_date |
The service supports the 159 currencies for which the data source publishes rates and that are valid ISO 4217
codes (there are about 180 currencies in the world). A table containing all the conversion rates for all the
possible combinations would have 159 * 159 = 25.281 records per rate_date.
We can keep the cross rates for the 12 most used currencies:
USD, EUR, GBP, CHF, JPY, HKD, CAD, CNY, AUD, BRL, RUB, MXN. 
(12 * 12 = 144 records, including the 12 rates of a currency to itself) plus a conversion rate between each
remaining currency and the USD (159 - 12 = 147 records).
Each time we want to convert between a different currency, i.e. from ARS to EGP we can do:
from ARS to USD, then from USD to EGP.
Such table contains only 144 + 147 = 291 records per rate_date.

Source of the rates: https://open.er-api.com/v6/latest/USD (ExchangeRate-API, free tier, USD base, updated daily).
The free tier is fine for development and demos; check its terms of use before using it as the production feed.

# Data storage: latest and historic rates

Keeping every date in a single table would make it grow without bound, so the rates are stored in two tables
with the same columns (`from_currency`, `to_currency`, `rate NUMERIC(22,12)`, `rate_date`):

| table | content | primary key | used by |
|-------|---------|-------------|---------|
| `conversion_rates` | only the rates of the latest rate_date (about 312 rows) | (from_currency, to_currency) | `GET /api/cc` through `ConversionRatesRepository` |
| `conversion_rates_historic` | all the present and past rates, one set per rate_date | (rate_date, from_currency, to_currency) | `GET /api/cc/historic` through `ConversionRatesHistoricRepository` |

Both tables live in the `cc` schema of the `quotes` PostgreSQL database (`localhost:5432`, user/password `quotes`).
The public schema of that database belongs to other applications. The schema is selected in `application.properties`
(`spring.datasource.hikari.schema`, `spring.flyway.schemas` and `hibernate.default_schema`), and Flyway creates it
and keeps its `flyway_schema_history` table there.

Each table has its own JPA entity, Spring Data repository and output adapter in `adapter/out/persistence`
(`ConversionRatesJpaAdapter` and `ConversionRatesHistoricJpaAdapter`). The schema is managed by the Flyway
migrations in `src/main/resources/db/migration` (never edit an applied migration, add a new one).

## Sample data

`scripts/sample_rates.sql` is a standalone script (not a Flyway migration) that loads sample rates for development:
291 rows per date (the 144 cross rates of the 12 main currencies plus one rate to USD for each of the other 147
currencies). The latest date (2026-12-01) uses real rates from open.er-api.com (USD base, fetched on 2026-11-30)
and goes to both tables; 2026-09-01, 2026-10-01 and 2026-11-01 are made up and go only to
`conversion_rates_historic`. `SampleRatesScriptTest` checks that it runs against the Flyway schema.

## Monthly rates load (batch process)

On the first day of each month a batch process loads the new rates in a single transaction:
1. Delete all the records from `conversion_rates` and insert the records of the new month.
2. Insert the same new records in `conversion_rates_historic`.

Both tables must be updated together: `conversion_rates` always holds the latest set that also exists in
`conversion_rates_historic`. The application services rely on all the rates returned by one repository call
sharing the same rate_date, otherwise they throw `CorruptedConversionRatesException`.
The batch process is not implemented yet.

# Architecture

This project follows the hexagonal architecture. The code is distributed among the folders:
- domain: it contains the domain objects. These follows the Domain Driven Design (DDD) principles.
- application: it contains the application services and the input and output ports
- adapter: it contains the input adapters (REST Controllers) and output adapters (JPA repositories) and infrastructure code

An Open Api Specification v3.0.3 file openapi.yml must be always synchronized with the Java code.
`OpenApiSpecificationTest` fails if the paths, operations or query parameters of `openapi.yml` differ from
the ones springdoc generates from the controllers.

Errors are translated to RFC 9457 problem details by `RestExceptionHandler`: 400 for invalid requests,
404 when there are no rates for the request, 500 (without details) when the stored rates are inconsistent.
