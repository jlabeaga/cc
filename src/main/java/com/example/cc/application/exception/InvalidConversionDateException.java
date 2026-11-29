package com.example.cc.application.exception;

/**
 * The requested conversion date is not acceptable (e.g. it is in the future).
 */
public class InvalidConversionDateException extends RuntimeException {

    public InvalidConversionDateException(String message) {
        super(message);
    }
}
