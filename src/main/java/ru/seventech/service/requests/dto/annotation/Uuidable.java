package ru.seventech.service.requests.dto.annotation;

import java.util.UUID;

/**
 * Класс, реализующий интерфейс, считывается как сложный объект для fetchFields
 */
public interface Uuidable {
    UUID getUuid();
}
