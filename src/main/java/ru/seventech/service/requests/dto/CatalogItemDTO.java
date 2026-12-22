package ru.seventech.service.requests.dto;

import lombok.NoArgsConstructor;
import ru.seventech.service.requests.dto.annotation.Uuidable;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

@NoArgsConstructor
public class CatalogItemDTO extends HashMap<String, Object> implements Uuidable {

    public UUID getUuid() {
        Object uuid = get("uuid");
        if (uuid instanceof String) {
            return UUID.fromString((String) uuid);
        } else if (uuid instanceof UUID) {
            return (UUID) uuid;
        }
        return null;
    }

    public CatalogItemDTO(UUID uuid) {
        put("uuid", uuid);
    }

    public CatalogItemDTO(Map<String, Object> fields) {
        putAll(fields);
    }

}
