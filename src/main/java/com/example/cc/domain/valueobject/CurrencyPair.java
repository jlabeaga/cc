package com.example.cc.domain.valueobject;

import com.example.cc.domain.exception.InvalidCurrencyException;

/**
 * An ordered pair of currencies (from, to). Direction matters: EUR/USD is not USD/EUR.
 *
 * @throws InvalidCurrencyException if any of the currencies is null
 */
public record CurrencyPair(Currency from, Currency to) {

    public CurrencyPair {
        if (from == null) {
            throw new InvalidCurrencyException("From currency must not be null");
        }
        if (to == null) {
            throw new InvalidCurrencyException("To currency must not be null");
        }
    }

    public static CurrencyPair of(Currency from, Currency to) {
        return new CurrencyPair(from, to);
    }
}
