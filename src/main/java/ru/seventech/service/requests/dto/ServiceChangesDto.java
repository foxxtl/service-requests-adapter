package ru.seventech.service.requests.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;
import ru.seventech.service.requests.dto.annotation.Uuidable;

import java.time.OffsetDateTime;
import java.util.UUID;

@Getter
@Setter
@JsonIgnoreProperties(ignoreUnknown = true)
@Schema(description = "DTO для детализации service_change_request")
public class ServiceChangesDto {

    private UUID uuid;
    private String oldValue;
    private String newValue;
    private ServiceLabelMappingDto serviceLabelMappingId;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss.SSSZ")
    private OffsetDateTime creationDate;

    @Getter
    @Setter
    public static class ServiceLabelMappingDto implements Uuidable {
        private UUID uuid;
        private String code;
        private String captionLk;
        private String captionMdm;
        private String tooltipText;
        private String attributeType;
    }
}
