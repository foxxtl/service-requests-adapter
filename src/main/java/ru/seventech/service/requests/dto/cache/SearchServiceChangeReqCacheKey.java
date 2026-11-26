package ru.seventech.service.requests.dto.cache;

import org.springframework.data.domain.Pageable;

import java.util.HashMap;

public record SearchServiceChangeReqCacheKey(HashMap<String, Object> filter, Pageable pageable) {
}
