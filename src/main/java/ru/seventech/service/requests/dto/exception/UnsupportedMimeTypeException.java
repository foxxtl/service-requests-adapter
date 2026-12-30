package ru.seventech.service.requests.dto.exception;

//TODO 415 код
public class UnsupportedMimeTypeException extends RuntimeException {

    public UnsupportedMimeTypeException(final String message) {
        super(message);
    }
}
