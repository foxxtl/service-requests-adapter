package ru.seventech.service.requests.service.request;

import org.springframework.data.domain.Pageable;
import ru.seventech.service.requests.dto.api.ItemSearchRequestDto;
import ru.seventech.service.requests.dto.api.PageResponse;
import ru.seventech.service.requests.dto.service.ServiceCommonDto;
import ru.seventech.service.requests.dto.service.ServiceDto;

import java.util.UUID;

public interface ServiceResearchService {

    /**
     * Метод поиска запроса
     */
    PageResponse<ServiceCommonDto> search(ItemSearchRequestDto requestDto, Pageable pageable);


    /**
     * Метод получения запроса по идентификатору
     */
    ServiceDto getItem(UUID uuid);

}
