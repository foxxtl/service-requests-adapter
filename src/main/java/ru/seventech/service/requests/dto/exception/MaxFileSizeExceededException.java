package ru.seventech.service.requests.dto.exception;

//TODO 413 код
public class MaxFileSizeExceededException extends RuntimeException {

    public MaxFileSizeExceededException(String message) {
        super(message);
    }
}
