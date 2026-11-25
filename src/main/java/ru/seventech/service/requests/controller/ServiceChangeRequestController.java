package ru.seventech.service.requests.controller;

import io.swagger.v3.oas.annotations.Operation;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ru.seventech.service.requests.dto.ItemSearchRequestDto;
import ru.seventech.service.requests.dto.ServiceChangeRequestSearchDto;
import ru.seventech.service.requests.dto.mdm.ItemParamsRequestDTO;
import ru.seventech.service.requests.dto.mdm.PageResponse;
import ru.seventech.service.requests.dto.service.ServiceChangeRequestDto;
import ru.seventech.service.requests.dto.service.ServiceDto;
import ru.seventech.service.requests.service.request.ProviderService;

import java.util.List;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping(value = "/api/v1/service_change_request")
@PreAuthorize("@baseSecurityHelper.getCurrentUserOnline().hasAnyRole({'service_req_employee','service_req_chief','service_req_provider'})")
public class ServiceChangeRequestController {

    private final ProviderService providerService;

    @PostMapping("/search")
    @Operation(summary = "Получение перечня запросов Провайдера, доступных пользователю")
    public PageResponse<ServiceChangeRequestSearchDto> search(@RequestBody ItemSearchRequestDto requestDTO) {
        return providerService.search(requestDTO.getChangeRequestFilter());
    }

    @GetMapping("/{uuid}")
    @Operation(summary = "Получение данных запроса Провайдера, доступных пользователю")
    public ServiceDto getItem(@PathVariable UUID uuid) {
        return providerService.getItem(uuid);
    }


}
