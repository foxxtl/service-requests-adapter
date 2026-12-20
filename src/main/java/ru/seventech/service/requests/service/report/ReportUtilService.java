package ru.seventech.service.requests.service.report;

import org.apache.commons.lang3.StringUtils;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import ru.seventech.service.requests.dto.enums.ReportCatalogType;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

import static java.util.Objects.isNull;

public class ReportUtilService {

    protected static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("dd.MM.yyyy");
    protected static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

    protected static final List<String> SERVICE_HEADERS = List.of(
            "Наименование услуги",
            "Код услуги",
            "Статус публикации в ЕКУ",
            "Провайдер услуги",
            "Дата формирования запроса",
            "Дата актуализации услуги",
            "Есть запрос в работе"
    );

    protected static final List<String> SERVICE_CHANGE_REQUEST_HEADERS = List.of(
            "Код услуги",
            "Наименование услуги",
            "Провайдер",
            "Сотрудник РЭЦ, ответственный за согласование Запроса",
            "Дата формирования запроса",
            "Дата закрытия запроса",
            "Текущий статус",
            "Дата присвоения текущего статуса",
            "Дата отправки запроса в РЭЦ"
    );

    protected List<String> getHeaders(ReportCatalogType type) {
        switch (type) {
            case SERVICE -> {
                return SERVICE_HEADERS;
            }
            case SERVICE_CHANGE_REQUEST -> {
                return SERVICE_CHANGE_REQUEST_HEADERS;
            }
            default -> throw new IllegalArgumentException("Неизвестный тип отчета: " + type);
        }
    }

    protected String getStringValue(Object value) {
        return isNull(value) ? StringUtils.EMPTY : value.toString();
    }

    protected String dateToString(LocalDate date) {
        return isNull(date) ? StringUtils.EMPTY : date.format(DATE_FORMATTER);
    }

    protected String dateToString(OffsetDateTime date) {
        return isNull(date) ? StringUtils.EMPTY : date.format(DATE_TIME_FORMATTER);
    }

    public HttpHeaders reportHeaders() {
        HttpHeaders headers = new HttpHeaders();
        headers.setCacheControl(CacheControl.noCache());
        headers.setContentDisposition(
                ContentDisposition.attachment()
                        .filename("Список услуг.xlsx", StandardCharsets.UTF_8)
                        .build()
        );
        headers.setContentType(
                MediaType.parseMediaType(
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                )
        );
        return headers;
    }

}
