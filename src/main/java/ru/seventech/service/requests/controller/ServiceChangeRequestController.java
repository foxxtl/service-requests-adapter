package ru.seventech.service.requests.controller;

import io.swagger.v3.oas.annotations.Operation;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ru.seventech.service.requests.dto.SaveChangesDto;
import ru.seventech.service.requests.dto.ServiceChangeRequestFilterDto;
import ru.seventech.service.requests.dto.ServiceChangeRequestSimpleDto;
import ru.seventech.service.requests.dto.mdm.CatalogItemDTO;
import ru.seventech.service.requests.dto.mdm.PageResponse;
import ru.seventech.service.requests.dto.service.ServiceDto;
import ru.seventech.service.requests.service.request.ServiceChangeRequestService;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping(value = "/api/v1/service-change-request")
//@PreAuthorize("@baseSecurityHelper.getCurrentUserOnline().hasAnyRole({'service_reg_admin','service_reg_chief_admin','service_req_provider'})")
public class ServiceChangeRequestController {

    private final ServiceChangeRequestService serviceChangeRequestService;

    //TODO: лишние атрибуты ответа orgProviderId, sendToRecDate
    @PostMapping("/search")
    @Operation(summary = "Получение перечня запросов Провайдера, доступных пользователю")
    public PageResponse<ServiceChangeRequestSimpleDto> search(@RequestBody ServiceChangeRequestFilterDto requestDTO,
                                                              @ParameterObject Pageable pageable) {
        return serviceChangeRequestService.search(requestDTO.getChangeRequestFilter(), pageable);
    }

    @GetMapping("/{uuid}")
    @Operation(summary = "Получение данных запроса Провайдера, доступных пользователю")
    public ServiceDto getItem(@PathVariable UUID uuid) {
        return serviceChangeRequestService.getItem(uuid);
    }

    @PostMapping("/create")
    @Operation(summary = "Создание запроса")
//    @PreAuthorize("@baseSecurityHelper.getCurrentUserOnline().hasAnyRole({'service_req_provider'})")
    public CatalogItemDTO create(@RequestBody Map<String, UUID> requestBody) {
        return serviceChangeRequestService.create(requestBody.get("serviceUuid"));
    }

    /**
     * Сохраняет изменения по услуге.
     * Вариант 1 - Фронт передает объект с формы + uuid услуги. Я получаю из БД текущий объект и сравниваю
     * Вариант 2 - Фронт передает старый и новый объект. Я сравниваю.

     */
    @PostMapping("/{uuid}/save-changes")
    @Operation(summary = "Сохранение изменений")
    public Map<String, List<Object>> getChanges(@PathVariable UUID uuid, @RequestBody SaveChangesDto services) {
        return serviceChangeRequestService.saveChanges(uuid, services);
    }

}
