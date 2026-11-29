# Project description

This project is a microservice to convert money amounts between different currencies.
It will receive a From currency a To currency and a list of amounts to be converted.
The result will be a map of pairs (from, to) containing the converted (to) values for
each source (from).

The conversion factors (rates) will be saved in a conversion_rates table:
| from | to | rate | rate_date |
There are about 180 different currencies in the world nowadays. A table containing all the conversion
rates for all the possible combinations would have 180 * 180 = 32.400 records per rate_date.
We can keep the cross rates for the 12 most used currencies:
USD, EUR, GBP, CHF, JPY, HKD, CAD, CNY, AUD, BRL, RUB, MXN. 
(12 * 12 = 144 records) plus a conversion rate between each remaining currency and the USD.
Each time we want to convert between a different curreny, i.e. from ARS to EGP we can do:
from ARS to USD, then from USD to EGP.
Such table contains only 144 + 180 - 12 = 312 records.

# Architecture

This project follows the hexagonal architecture. The code is distributed among the folders:
- domain: it contains the domain objects. These follows the Domain Driven Design (DDD) principles.
- application: it contains the application services and the input and output ports
- adapter: it contains the input adapters (REST Controllers) and output adapters (JPA repositories) and infrastructure code

An Open Api Specification v3.0.3 file openapi.yml must be always synchronized with the Java code.
