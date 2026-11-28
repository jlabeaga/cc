package com.example.cc.domain.valueobject;

import com.example.cc.domain.exception.ConversionRateNotFoundException;
import com.example.cc.domain.exception.InvalidConversionRatesException;
import com.example.cc.domain.exception.InvalidCurrencyException;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Immutable lookup table with the conversion {@link Factor} for each (from, to) currency pair.
 * The factor is the amount of "to" currency obtained for one unit of "from" currency.
 *
 * <p>{@link #rateFor} resolves a rate in this order:
 * <ol>
 *   <li>same currency: {@link Factor#ONE}</li>
 *   <li>the direct rate (from, to)</li>
 *   <li>the inverse of the opposite rate: 1 / (to, from)</li>
 *   <li>through USD: (from, USD) x (USD, to), where each leg is itself resolved
 *       as a direct rate or, failing that, an inverse rate</li>
 * </ol>
 */
public class ConversionRates {

    private static final Currency USD = Currency.of("USD");

    private final Map<CurrencyPair, Factor> rates;

    /**
     * @throws InvalidConversionRatesException if the map, any of its pairs or any of its factors is null
     */
    public ConversionRates(Map<CurrencyPair, Factor> rates) {
        if (rates == null) {
            throw new InvalidConversionRatesException("Conversion rates must not be null");
        }
        Map<CurrencyPair, Factor> copy = new HashMap<>();
        rates.forEach((pair, factor) -> {
            if (pair == null) {
                throw new InvalidConversionRatesException("Conversion rates must not contain null pairs");
            }
            if (factor == null) {
                throw new InvalidConversionRatesException("Conversion rate for " + pair + " must not be null");
            }
            copy.put(pair, factor);
        });
        this.rates = Map.copyOf(copy);
    }

    /**
     * @throws InvalidCurrencyException        if any currency is null
     * @throws ConversionRateNotFoundException if no rate can be resolved for the given pair
     */
    public Factor rateFor(Currency from, Currency to) {
        if (from == null) {
            throw new InvalidCurrencyException("From currency must not be null");
        }
        if (to == null) {
            throw new InvalidCurrencyException("To currency must not be null");
        }
        if (from.equals(to)) {
            return Factor.ONE;
        }
        return directOrInverse(from, to)
                .or(() -> viaUsd(from, to))
                .orElseThrow(() -> new ConversionRateNotFoundException(
                        "No conversion rate found from " + from.code() + " to " + to.code()));
    }

    private Optional<Factor> directOrInverse(Currency from, Currency to) {
        Factor direct = rates.get(new CurrencyPair(from, to));
        if (direct != null) {
            return Optional.of(direct);
        }
        Factor opposite = rates.get(new CurrencyPair(to, from));
        if (opposite != null) {
            return Optional.of(Factor.ONE.divide(opposite));
        }
        return Optional.empty();
    }

    private Optional<Factor> viaUsd(Currency from, Currency to) {
        if (from.equals(USD) || to.equals(USD)) {
            return Optional.empty(); // the direct/inverse lookup above already covered this
        }
        return directOrInverse(from, USD).flatMap(toUsd ->
                directOrInverse(USD, to).map(toTarget -> toUsd.multiply(toTarget)));
    }
}
