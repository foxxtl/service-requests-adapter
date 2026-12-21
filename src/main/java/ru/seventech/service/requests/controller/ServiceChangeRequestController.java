package ru.seventech.service.requests.controller;

import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ru.seventech.service.requests.dto.api.CommentRequestDto;
import ru.seventech.service.requests.dto.api.ServiceChangeRequestFilterDto;
import ru.seventech.service.requests.dto.service_change_request.ServiceChangeRequestDto;
import ru.seventech.service.requests.dto.CatalogItemDTO;
import ru.seventech.service.requests.dto.api.PageResponse;
import ru.seventech.service.requests.dto.service.ServiceDto;
import ru.seventech.service.requests.service.request.ServiceChangeRequestServiceImpl;

import java.util.Map;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping(value = "/api/v1/service-change-request")
//@PreAuthorize("@baseSecurityHelper.getCurrentUserOnline().hasAnyRole({'service_reg_admin','service_reg_chief_admin','service_req_provider'})")
public class ServiceChangeRequestController {

    private final ServiceChangeRequestServiceImpl serviceChangeRequestServiceImpl;

    //TODO: лишние атрибуты ответа orgProviderId, sendToRecDate
    @PostMapping("/search")
    @Operation(summary = "Получение перечня запросов Провайдера, доступных пользователю")
    public PageResponse<ServiceChangeRequestDto> search(@RequestBody ServiceChangeRequestFilterDto requestDTO,
                                                        @ParameterObject Pageable pageable) {
        return serviceChangeRequestServiceImpl.search(requestDTO.getChangeRequestFilter(), pageable);
    }

    @GetMapping("/{uuid}")
    @Operation(summary = "Получение данных запроса Провайдера, доступных пользователю")
    public ServiceDto getItem(@PathVariable UUID uuid) {
        return serviceChangeRequestServiceImpl.getItem(uuid);
    }

    @PostMapping("/create")
    @Operation(summary = "Создание запроса")
//    @PreAuthorize("@baseSecurityHelper.getCurrentUserOnline().hasAnyRole({'service_req_provider'})")
    public CatalogItemDTO create(@RequestBody Map<String, UUID> requestBody) {
        return serviceChangeRequestServiceImpl.create(requestBody.get("serviceUuid"));
    }

    /**
     * Сохраняет изменения по услуге.
     * Вариант 1 - Фронт передает объект с формы + uuid услуги. Я получаю из БД текущий объект и сравниваю
     * Вариант 2 - Фронт передает старый и новый объект. Я сравниваю.
     *
     */
    @PostMapping("/{uuid}/save-changes")
    @Operation(summary = "Сохранение изменений")
    public ResponseEntity<HttpStatus> saveChanges(@PathVariable UUID uuid, @RequestBody ServiceDto newServiceDto) {
        serviceChangeRequestServiceImpl.saveChanges(uuid, newServiceDto);
        return ResponseEntity.ok(HttpStatus.OK);
    }
    
    @PostMapping("/{uuid}/save-history")
    @Operation(summary = "Изменить статус запроса")
    public ResponseEntity<HttpStatus> changeStatus(@PathVariable UUID uuid, @RequestBody Map<String, String> requestBody) {
        serviceChangeRequestServiceImpl.changeStatus(uuid, requestBody.get("statusCode"));
        return ResponseEntity.ok(HttpStatus.OK);
    }

    @PostMapping("/{uuid}/comment")
    @Operation(summary = "Метод создания/изменения комментария запроса")
    public ResponseEntity<HttpStatus> processComment(@PathVariable UUID uuid, @RequestBody @Valid CommentRequestDto requestDto) {
        serviceChangeRequestServiceImpl.processComment(uuid, requestDto);
        return ResponseEntity.ok(HttpStatus.OK);
    }



}
