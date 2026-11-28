package com.example.cc.domain.valueobject;

import com.example.cc.domain.exception.InvalidCurrencyException;

import java.util.Locale;

/**
 * A currency, identified by its ISO 4217 alpha-3 code (e.g. "EUR", "GBP").
 * The code is normalized to upper case.
 *
 * @throws InvalidCurrencyException if the code is null or not a valid ISO 4217 code
 */
public record Currency(String code) {

    public Currency {
        if (code == null) {
            throw new InvalidCurrencyException("Currency code must not be null");
        }
        code = code.trim().toUpperCase(Locale.ROOT);
        try {
            java.util.Currency.getInstance(code);
        } catch (IllegalArgumentException e) {
            throw new InvalidCurrencyException(
                    "Invalid ISO 4217 currency code: '" + code + "'");
        }
    }

    /**
     * The English display name of the currency (e.g. "Euro" for "EUR"), derived from the code.
     */
    public String name() {
        return java.util.Currency.getInstance(code).getDisplayName(Locale.ENGLISH);
    }

    public static Currency of(String code) {
        return new Currency(code);
    }
}
