package ru.seventech.service.requests.service;

import lombok.RequiredArgsConstructor;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import ru.seventech.basetemplate.error.CustomMessageException;
import ru.seventech.service.requests.dto.ItemSearchRequestDto;
import ru.seventech.service.requests.dto.ReportCatalogType;
import ru.seventech.service.requests.dto.ServiceChangeRequestSearchDto;
import ru.seventech.service.requests.dto.service.ServiceChangeRequestDto;
import ru.seventech.service.requests.dto.service.ServiceReqAddValuesDto;
import ru.seventech.service.requests.dto.service.ServiceSearchDto;
import ru.seventech.service.requests.service.request.ServiceResearchService;

import java.io.ByteArrayOutputStream;
import java.util.List;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class ReportService extends ReportUtilService {

    private final ServiceResearchService serviceResearchService;

    public byte[] createXlsReport(ItemSearchRequestDto requestDTO, ReportCatalogType type, Pageable pageable) {
        List<ServiceSearchDto<ServiceChangeRequestSearchDto>> serviceList = serviceResearchService.search(requestDTO, pageable).getContent();
        List<String> headers = getHeaders(type);

        try (XSSFWorkbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {

            Sheet sheet = workbook.createSheet("Услуги");
            Row headerRow = sheet.createRow(0);
            for (int i = 0; i < headers.size(); i++) {
                headerRow.createCell(i).setCellValue(headers.get(i));
            }
            fillSheet(sheet, type, serviceList);
            for (int i = 0; i < headers.size(); i++) {
                sheet.autoSizeColumn(i);
            }
            workbook.write(outputStream);
            return outputStream.toByteArray();
        } catch (Exception e) {
            throw new CustomMessageException("Ошибка формирования XLSX-отчета", e);
        }
    }

    private void fillSheet(Sheet sheet, ReportCatalogType type, List<ServiceSearchDto<ServiceChangeRequestSearchDto>> serviceList) {
        switch (type) {
            case SERVICE -> fillServiceSheet(sheet, serviceList);
            case SERVICE_CHANGE_REQUEST -> fillServiceChangeReqSheet(sheet, serviceList);
            default -> throw new IllegalArgumentException("Неизвестный тип отчета: " + type);
        }
    }

    private void fillServiceSheet(Sheet sheet, List<ServiceSearchDto<ServiceChangeRequestSearchDto>> serviceList) {
        int rowIndex = 1;

        for (ServiceSearchDto<ServiceChangeRequestSearchDto> service : serviceList) {
            int cellIndex = 0;
            Row row = sheet.createRow(rowIndex++);

            row.createCell(cellIndex++).setCellValue(getStringValue(service.getProductName()));
            row.createCell(cellIndex++).setCellValue(getStringValue(service.getProductNumber()));
            row.createCell(cellIndex++).setCellValue(getStringValue(service.getPublicPortalEKU().getValue()));
            row.createCell(cellIndex++).setCellValue(getStringValue(service.getOrgCaption()));

//            ServiceChangeRequestDto serviceChangeRequest = !Objects.isNull(service.getServiceChangeRequest()) ? service.getServiceChangeRequest().get(0) : new ServiceChangeRequestDto();
            ServiceChangeRequestDto serviceChangeRequest = new ServiceChangeRequestDto();
            ServiceReqAddValuesDto reqAddValuesDto = Objects.nonNull(service.getServiceReqAddValues()) ? service.getServiceReqAddValues() : new ServiceReqAddValuesDto();

            row.createCell(cellIndex++).setCellValue(dateToString(serviceChangeRequest.getCreateDate()));
            row.createCell(cellIndex++).setCellValue(dateToString(reqAddValuesDto.getServiceActualizeDate()));
            row.createCell(cellIndex).setCellValue(getStringValue(serviceChangeRequest.getRequestNumber()));
        }
    }

    private void fillServiceChangeReqSheet(Sheet sheet, List<ServiceSearchDto<ServiceChangeRequestSearchDto>> serviceList) {
        int rowIndex = 1;

        serviceList.removeIf(service -> Objects.isNull(service.getServiceChangeRequest()));

        for (ServiceSearchDto<ServiceChangeRequestSearchDto> service : serviceList) {
            int cellIndex = 0;
            Row row = sheet.createRow(rowIndex++);
//            ServiceChangeRequestDto serviceChangeRequest = service.getServiceChangeRequest();
            ServiceChangeRequestDto serviceChangeRequest = new ServiceChangeRequestDto();
            row.createCell(cellIndex++).setCellValue(getStringValue(serviceChangeRequest.getRequestNumber()));
            row.createCell(cellIndex++).setCellValue(getStringValue(serviceChangeRequest.getServiceId().getProductNumber()));
            row.createCell(cellIndex++).setCellValue(getStringValue(serviceChangeRequest.getOrgProviderId().getCaption()));
            row.createCell(cellIndex++).setCellValue(getStringValue(serviceChangeRequest.getRecEmployeeId().getFullName()));
            row.createCell(cellIndex++).setCellValue(dateToString(serviceChangeRequest.getCreateDate()));
            row.createCell(cellIndex++).setCellValue(dateToString(serviceChangeRequest.getFinishDate()));
            row.createCell(cellIndex++).setCellValue(getStringValue(serviceChangeRequest.getCurrentStatusId().getCaption()));
            row.createCell(cellIndex++).setCellValue(dateToString(serviceChangeRequest.getCurrentStatusDate()));
            row.createCell(cellIndex).setCellValue(dateToString(serviceChangeRequest.getSendToRecDate()));
        }
    }


}
