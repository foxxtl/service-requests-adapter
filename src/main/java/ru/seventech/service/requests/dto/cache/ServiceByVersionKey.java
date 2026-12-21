package ru.seventech.service.requests.dto.cache;

import java.util.UUID;

public record ServiceByVersionKey(UUID serviceUuid, Integer version) {
}
