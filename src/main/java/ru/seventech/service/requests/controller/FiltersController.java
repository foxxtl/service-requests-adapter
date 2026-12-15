package ru.seventech.service.requests.controller;

import io.swagger.v3.oas.annotations.Operation;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ru.seventech.service.requests.dto.OrgDto;
import ru.seventech.service.requests.dto.UserProfileDto;
import ru.seventech.service.requests.dto.mdm.PageResponse;
import ru.seventech.service.requests.service.FilterService;

import java.util.Map;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping(value = "/api/v1/filters")
//@PreAuthorize("@baseSecurityHelper.getCurrentUserOnline().hasAnyRole({'service_reg_admin','service_reg_chief_admin'})")
public class FiltersController {
    private final FilterService filterService;

    @PostMapping("/find-providers")
    @Operation(summary = "Получение списка Провайдеров услуг, доступных для фильтрации")
    public PageResponse<OrgDto> findProviders(@RequestBody Map<String, UUID> requestBody,
                                              @ParameterObject Pageable pageable) {
        return filterService.findProviders();
    }

    @PostMapping("/find-rec-admin")
    @Operation(summary = "Получение списка сотрудников РЭЦ, доступных для назначения на запрос")
    public PageResponse<UserProfileDto> findRecAdmin(@RequestBody Map<String, String> requestBody,
                                                     @ParameterObject Pageable pageable) {
        return filterService.findRecAdmin(requestBody.get("fullName"), pageable);
    }

}
