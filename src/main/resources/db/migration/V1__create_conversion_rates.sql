-- conversion_rates: only the rates of the latest rate_date, a single row per currency pair.
CREATE TABLE conversion_rates (
    from_currency VARCHAR(3)      NOT NULL,
    to_currency   VARCHAR(3)      NOT NULL,
    rate          NUMERIC(22, 12) NOT NULL CHECK (rate > 0),
    rate_date     DATE            NOT NULL,
    PRIMARY KEY (from_currency, to_currency)
);

-- conversion_rates_historic: every rate ever loaded (present and past), one set per rate_date.
CREATE TABLE conversion_rates_historic (
    from_currency VARCHAR(3)      NOT NULL,
    to_currency   VARCHAR(3)      NOT NULL,
    rate          NUMERIC(22, 12) NOT NULL CHECK (rate > 0),
    rate_date     DATE            NOT NULL,
    PRIMARY KEY (rate_date, from_currency, to_currency)
);
