package ru.seventech.service.requests.service.request;

import org.springframework.data.domain.Pageable;
import ru.seventech.service.requests.dto.CatalogItemDTO;
import ru.seventech.service.requests.dto.api.CommentRequestDto;
import ru.seventech.service.requests.dto.api.PageResponse;
import ru.seventech.service.requests.dto.service.ServiceDto;
import ru.seventech.service.requests.dto.service_change_request.ServiceChangeRequestDto;

import java.util.Map;
import java.util.UUID;

public interface ServiceChangeRequestService {

    /**
     * Метод поиска запроса
     */
    PageResponse<ServiceChangeRequestDto> search(Map<String, Object> serviceChangeReqFilter, Pageable pageable);


    /**
     * Метод получения запроса по идентификатору
     */
    ServiceDto getItem(UUID uuid);


    /**
     * Метод создает запрос и логирует действия
     */
    CatalogItemDTO create(UUID serviceUuid);


    /**
     * Проверяет роль пользователя и автора последнего комментария, в зависимости от результата создает/обновляет комментарий.
     */
    void processComment(UUID uuid, CommentRequestDto requestDto);


    /**
     * Метод изменяет текущий статус запроса и логирует действие
     */
    void changeStatus(UUID uuid, String statusCode);


    /**
     * Фиксирует изменения, которые пользователь хочет внести в сущность услуги в рамках своего запроса и сохраняет в детализацию service_changes.
     *
     * @param uuid          запроса на изменение услуги
     * @param newServiceDto обновленное dto услуги
     */
    void saveChanges(UUID uuid, ServiceDto newServiceDto);
}
