# Project description

This project is a microservice to convert money amounts between different currencies.
It will receive a From currency a To currency and a list of amounts to be converted.
The result will be a map of pairs (from, to) containing the converted (to) values for each sourece (from).

# Architecture

This project follows the hexagonal architecture. The code is distributed among the folders:
- domain: it contains the domain objects. These follows the Domain Driven Design (DDD) principles.
- application: it contains the application services and the input and output ports
- adapter: it contains the input adapters (REST Controllers) and output adapters (JPA repositories) and infrastructure code

An Open Api Specification v3.0.3 file openapi.yml must be always synchronized with the Java code.
