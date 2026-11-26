package ru.seventech.service.requests.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import ru.seventech.service.requests.dto.ItemSearchRequestDto;
import ru.seventech.service.requests.dto.enums.ReportCatalogType;
import ru.seventech.service.requests.service.ReportService;

@RestController
@RequiredArgsConstructor
@RequestMapping(value = "/api/v1/report")
//@PreAuthorize("@baseSecurityHelper.getCurrentUserOnline().hasAnyRole({'service_req_employee','service_req_chief'})")
public class ReportController {

    private final ReportService reportService;

    // TODO: 1. Проверить работу метода.
    @PostMapping("/create")
    @Operation(summary = "Формирование XLSX отчета")
//    @PreAuthorize("@baseSecurityHelper.getCurrentUserOnline().hasAnyRole({'service_req_provider'})")
    public ResponseEntity<byte[]> report(@RequestBody ItemSearchRequestDto requestDTO, @ParameterObject Pageable pageable,
                                         @Parameter(description = "Тип запроса", required = true,
                                                 schema = @Schema(type = "string", allowableValues = {"service", "service_change_request"})
                                         )
                                         @RequestParam String type) {
        byte[] report = reportService.createXlsReport(requestDTO, ReportCatalogType.fromOrigin(type), pageable);
        return new ResponseEntity<>(report, reportService.reportHeaders(), HttpStatus.OK);
    }
}
