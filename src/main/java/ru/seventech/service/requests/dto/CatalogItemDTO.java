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
        UUID uuid = (UUID) get("uuid");
        return Objects.isNull(uuid) ? null : uuid;
    }

    public CatalogItemDTO(UUID uuid) {
        put("uuid", uuid);
    }

    public CatalogItemDTO(Map<String, Object> fields) {
        putAll(fields);
    }

}
