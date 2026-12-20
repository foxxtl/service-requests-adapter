package ru.seventech.service.requests.dto.cache;

import org.springframework.data.domain.Pageable;
import ru.seventech.service.requests.dto.api.ItemSearchRequestDto;

public record SearchServiceCacheKey(ItemSearchRequestDto requestBody, Pageable pageable) {
}
