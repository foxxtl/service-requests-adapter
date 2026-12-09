package ru.seventech.service.requests.controller;

import io.swagger.v3.oas.annotations.Operation;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ru.seventech.service.requests.dto.OrgDto;
import ru.seventech.service.requests.dto.mdm.PageResponse;
import ru.seventech.service.requests.service.FilterService;

@RestController
@RequiredArgsConstructor
@RequestMapping(value = "/api/v1/filters")
//@PreAuthorize("@baseSecurityHelper.getCurrentUserOnline().hasAnyRole({'service_reg_admin','service_reg_chief_admin'})")
public class FiltersController {
    private final FilterService filterService;

    @GetMapping("/find-providers")
    @Operation(summary = "Получение списка Провайдеров услуг, доступных для фильтрации")
    public PageResponse<OrgDto> findProviders() {
        return filterService.findProviders();

    }

}
