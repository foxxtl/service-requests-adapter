package ru.seventech.service.requests.controller;

import io.swagger.v3.oas.annotations.Operation;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ru.seventech.service.requests.dto.OrgDto;
import ru.seventech.service.requests.dto.UserProfileDto;
import ru.seventech.service.requests.service.FilterService;

import java.util.List;
import java.util.Map;

@RestController
@RequiredArgsConstructor
@RequestMapping(value = "/api/v1/filters")
//@PreAuthorize("@baseSecurityHelper.getCurrentUserOnline().hasAnyRole({'service_reg_admin','service_reg_chief_admin'})")
public class FiltersController {
    private final FilterService filterService;

    @PostMapping("/find-providers")
    @Operation(summary = "Получение списка Провайдеров услуг, доступных для фильтрации")
    public List<OrgDto> findProviders(@RequestBody Map<String, String> requestBody) {
        return filterService.findProviders(requestBody.get("caption"));
    }

    @PostMapping("/find-rec-admin")
    @Operation(summary = "Получение списка сотрудников РЭЦ, доступных для назначения на запрос")
    public List<UserProfileDto> findRecAdmin(@RequestBody Map<String, String> requestBody) {
        return filterService.findRecAdmin(requestBody.get("fullName"));
    }

}
