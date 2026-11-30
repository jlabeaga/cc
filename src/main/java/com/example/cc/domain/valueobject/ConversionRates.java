package com.example.cc.domain.valueobject;

import com.example.cc.domain.exception.ConversionRateNotFoundException;
import com.example.cc.domain.exception.InvalidConversionRatesException;
import com.example.cc.domain.exception.InvalidCurrencyException;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Immutable lookup table with the conversion {@link Rate} for each (from, to) currency pair.
 * The rate is the amount of "to" currency obtained for one unit of "from" currency.
 *
 * <p>{@link #rateFor} resolves a rate in this order:
 * <ol>
 *   <li>same currency: {@link Rate#ONE}</li>
 *   <li>the direct rate (from, to)</li>
 *   <li>the inverse of the opposite rate: 1 / (to, from)</li>
 *   <li>through USD: (from, USD) x (USD, to), where each leg is itself resolved
 *       as a direct rate or, failing that, an inverse rate</li>
 * </ol>
 */
public class ConversionRates {

    private static final Currency USD = Currency.of("USD");

    private final Map<CurrencyPair, Rate> rates;

    /**
     * @throws InvalidConversionRatesException if the map, any of its pairs or any of its rates is null
     */
    public ConversionRates(Map<CurrencyPair, Rate> rates) {
        if (rates == null) {
            throw new InvalidConversionRatesException("Conversion rates must not be null");
        }
        Map<CurrencyPair, Rate> copy = new HashMap<>();
        rates.forEach((pair, rate) -> {
            if (pair == null) {
                throw new InvalidConversionRatesException("Conversion rates must not contain null pairs");
            }
            if (rate == null) {
                throw new InvalidConversionRatesException("Conversion rate for " + pair + " must not be null");
            }
            copy.put(pair, rate);
        });
        this.rates = Map.copyOf(copy);
    }

    /**
     * @throws InvalidCurrencyException        if any currency is null
     * @throws ConversionRateNotFoundException if no rate can be resolved for the given pair
     */
    public Rate rateFor(Currency from, Currency to) {
        if (from == null) {
            throw new InvalidCurrencyException("From currency must not be null");
        }
        if (to == null) {
            throw new InvalidCurrencyException("To currency must not be null");
        }
        if (from.equals(to)) {
            return Rate.ONE;
        }
        return directOrInverse(from, to)
                .or(() -> viaUsd(from, to))
                .orElseThrow(() -> new ConversionRateNotFoundException(
                        "No conversion rate found from " + from.code() + " to " + to.code()));
    }

    private Optional<Rate> directOrInverse(Currency from, Currency to) {
        Rate direct = rates.get(new CurrencyPair(from, to));
        if (direct != null) {
            return Optional.of(direct);
        }
        Rate opposite = rates.get(new CurrencyPair(to, from));
        if (opposite != null) {
            return Optional.of(Rate.ONE.divide(opposite));
        }
        return Optional.empty();
    }

    private Optional<Rate> viaUsd(Currency from, Currency to) {
        if (from.equals(USD) || to.equals(USD)) {
            return Optional.empty(); // the direct/inverse lookup above already covered this
        }
        return directOrInverse(from, USD).flatMap(toUsd ->
                directOrInverse(USD, to).map(toTarget -> toUsd.multiply(toTarget)));
    }
}
