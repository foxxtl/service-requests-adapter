package ru.seventech.service.requests.dto.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;
import ru.seventech.basetemplate.error.BadRequestException;

import java.util.Arrays;

@Getter
@AllArgsConstructor
public enum ReportCatalogType {

    SERVICE("service"),
    SERVICE_CHANGE_REQUEST("service_change_request");

    private final String origin;

    public static ReportCatalogType fromOrigin(String value) {
        return Arrays.stream(values())
                .filter(type -> type.origin.equalsIgnoreCase(value))
                .findFirst()
                .orElseThrow(() -> new BadRequestException("Неизвестный тип запроса: " + value));
    }
}
