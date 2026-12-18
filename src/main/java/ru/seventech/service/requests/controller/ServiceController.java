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
import ru.seventech.service.requests.dto.ItemSearchRequestDto;
import ru.seventech.service.requests.dto.NoticeRequestDto;
import ru.seventech.service.requests.dto.SaveChangesDto;
import ru.seventech.service.requests.dto.mdm.CatalogItemDTO;
import ru.seventech.service.requests.dto.mdm.PageResponse;
import ru.seventech.service.requests.dto.service.ServiceDto;
import ru.seventech.service.requests.dto.service.ServiceSearchDto;
import ru.seventech.service.requests.service.NoticeRequestService;
import ru.seventech.service.requests.service.request.ServiceResearchService;
import tools.jackson.databind.JsonNode;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping(value = "/api/v1/service")
//@PreAuthorize("@baseSecurityHelper.getCurrentUserOnline().hasAnyRole({'service_reg_admin','service_reg_chief_admin'})")
public class ServiceController {

    private final ServiceResearchService researchService;
    private final NoticeRequestService noticeRequestService;


    @PostMapping("/notice")
    @Operation(summary = "Рассылка уведомлений об актуализации сведений в услугах")
    public ResponseEntity<HttpStatus> notice(@RequestBody @Valid NoticeRequestDto noticeRequestDto) {
        noticeRequestService.notice(noticeRequestDto);
        return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
    }

    @PostMapping("/rec-actualize")
    @Operation(summary = "Метод подтверждения актуальности услуг сотрдуником РЭЦ")
    public ResponseEntity<HttpStatus> recActualize(@RequestBody @Valid NoticeRequestDto noticeRequestDto) {
        noticeRequestService.recActualize(noticeRequestDto);
        return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
    }

    @PostMapping("/search")
    @Operation(summary = "Получение перечня услуг, доступных пользователю")
//    @PreAuthorize("@baseSecurityHelper.getCurrentUserOnline().hasAnyRole({'service_req_provider'})")
    public PageResponse<ServiceSearchDto> search(@RequestBody ItemSearchRequestDto requestDTO,
                                                 @ParameterObject Pageable pageable) {
        return researchService.search(requestDTO, pageable);
    }


    @GetMapping("/{uuid}")
    @Operation(summary = "Получение данных услуги, доступной пользователю")
    public ServiceDto get(@PathVariable UUID uuid) {
        return researchService.getItem(uuid);
    }
}
