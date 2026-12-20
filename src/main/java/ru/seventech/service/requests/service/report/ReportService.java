package ru.seventech.service.requests.service.report;

import lombok.RequiredArgsConstructor;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import ru.seventech.basetemplate.error.CustomMessageException;
import ru.seventech.service.requests.dto.api.ItemSearchRequestDto;
import ru.seventech.service.requests.dto.service_change_request.ServiceChangeRequestCommonDto;
import ru.seventech.service.requests.dto.enums.ReportCatalogType;
import ru.seventech.service.requests.dto.service_change_request.ServiceChangeRequestDto;
import ru.seventech.service.requests.dto.service.ServiceReqAddValuesDto;
import ru.seventech.service.requests.dto.service.ServiceCommonDto;
import ru.seventech.service.requests.dto.service.fields.PortalEku;
import ru.seventech.service.requests.service.request.ServiceChangeRequestService;
import ru.seventech.service.requests.service.request.ServiceResearchService;

import java.io.ByteArrayOutputStream;
import java.util.List;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class ReportService extends ReportUtilService {

    private final ServiceResearchService serviceResearchService;
    private final ServiceChangeRequestService serviceChangeRequestService;

    public byte[] createXlsReport(ItemSearchRequestDto requestDTO, ReportCatalogType type, Pageable pageable) {
        List<String> headers = getHeaders(type);

        try (XSSFWorkbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {

            Sheet sheet = workbook.createSheet("Услуги");
            Row headerRow = sheet.createRow(0);
            for (int i = 0; i < headers.size(); i++) {
                headerRow.createCell(i).setCellValue(headers.get(i));
            }
            fillSheet(sheet, type, requestDTO, pageable);
            for (int i = 0; i < headers.size(); i++) {
                sheet.autoSizeColumn(i);
            }
            workbook.write(outputStream);
            return outputStream.toByteArray();
        } catch (Exception e) {
            throw new CustomMessageException("Ошибка формирования XLSX-отчета", e);
        }
    }

    private void fillSheet(Sheet sheet, ReportCatalogType type, ItemSearchRequestDto requestDTO, Pageable pageable) {
        switch (type) {
            case SERVICE -> fillServiceSheet(sheet, requestDTO, pageable);
            case SERVICE_CHANGE_REQUEST -> fillServiceChangeReqSheet(sheet, requestDTO, pageable);
            default -> throw new IllegalArgumentException("Неизвестный тип отчета: " + type);
        }
    }

    private void fillServiceSheet(Sheet sheet, ItemSearchRequestDto requestDTO, Pageable pageable) {
        int rowIndex = 1;
        List<ServiceCommonDto> serviceList = serviceResearchService.search(requestDTO, pageable).getContent();

        for (ServiceCommonDto service : serviceList) {
            int cellIndex = 0;
            Row row = sheet.createRow(rowIndex++);

            row.createCell(cellIndex++).setCellValue(getStringValue(service.getProductName()));
            row.createCell(cellIndex++).setCellValue(getStringValue(service.getProductNumber()));
            row.createCell(cellIndex++).setCellValue(getStringValue(PortalEku.valueFromId(service.getPublicPortalEKU())));
            row.createCell(cellIndex++).setCellValue(getStringValue(service.getOrgCaption()));

            ServiceChangeRequestCommonDto serviceChangeRequest = Objects.nonNull(service.getServiceChangeRequest()) ? service.getServiceChangeRequest() : new ServiceChangeRequestDto();
            ServiceReqAddValuesDto reqAddValuesDto = Objects.nonNull(service.getServiceReqAddValues()) ? service.getServiceReqAddValues() : new ServiceReqAddValuesDto();

            row.createCell(cellIndex++).setCellValue(dateToString(serviceChangeRequest.getCreateDate()));
            row.createCell(cellIndex++).setCellValue(dateToString(reqAddValuesDto.getServiceActualizeDate()));
            row.createCell(cellIndex).setCellValue(getStringValue(serviceChangeRequest.getRequestNumber()));
        }
    }

    private void fillServiceChangeReqSheet(Sheet sheet, ItemSearchRequestDto requestDTO, Pageable pageable) {
        int rowIndex = 1;
        List<ServiceChangeRequestCommonDto> changeReqList = serviceChangeRequestService.search(requestDTO.getChangeRequestFilter(), pageable).getContent();

        for (ServiceChangeRequestCommonDto serviceChangeRequest : changeReqList) {
            int cellIndex = 0;
            Row row = sheet.createRow(rowIndex++);
            row.createCell(cellIndex++).setCellValue(getStringValue(serviceChangeRequest.getRequestNumber()));
            row.createCell(cellIndex++).setCellValue(getStringValue(serviceChangeRequest.getServiceId().getProductNumber()));
            row.createCell(cellIndex++).setCellValue(getStringValue(serviceChangeRequest.getOrgProviderId().getCaption()));
            row.createCell(cellIndex++).setCellValue(getStringValue(serviceChangeRequest.getRecEmployeeFullName()));
            row.createCell(cellIndex++).setCellValue(dateToString(serviceChangeRequest.getCreateDate()));
            row.createCell(cellIndex++).setCellValue(dateToString(serviceChangeRequest.getFinishDate()));
            row.createCell(cellIndex++).setCellValue(getStringValue(serviceChangeRequest.getCurrentStatusId().getCaption()));
            row.createCell(cellIndex++).setCellValue(dateToString(serviceChangeRequest.getCurrentStatusDate()));
            row.createCell(cellIndex).setCellValue(dateToString(serviceChangeRequest.getSendToRecDate()));
        }
    }

}
