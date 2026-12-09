package ru.seventech.service.requests.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import ru.seventech.service.requests.dto.mdm.CatalogItemDTO;

import java.time.OffsetDateTime;
import java.util.UUID;

@Getter
@Setter
@JsonIgnoreProperties(ignoreUnknown = true)
@NoArgsConstructor
@Schema(description = "DTO справочника service_actions_log")
public class ServiceActionLogDto {

    private String author;

    private String logAction;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss.SSSZ")
    private OffsetDateTime logDateTime;

    private CatalogItemDTO serviceId;

    public ServiceActionLogDto (String author, String logAction, UUID serviceId) {
        this.author = author;
        this.logAction = logAction;
        this.serviceId = new CatalogItemDTO(serviceId);
        this.logDateTime = OffsetDateTime.now();
    }
}
