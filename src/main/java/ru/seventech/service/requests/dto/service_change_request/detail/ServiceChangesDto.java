package ru.seventech.service.requests.dto.service_change_request.detail;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import ru.seventech.service.requests.dto.ServiceLabelMappingDto;
import ru.seventech.service.requests.dto.annotation.Uuidable;

import java.time.OffsetDateTime;
import java.util.UUID;

@AllArgsConstructor
@Getter
@Setter
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
@Schema(description = "DTO для детализации service_change_request")
public class ServiceChangesDto implements Uuidable {

    private UUID uuid;
    private String oldValue;
    private String newValue;
    private ServiceLabelMappingDto serviceLabelMappingId;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss.SSSZ")
    private OffsetDateTime creationDate;

    public ServiceChangesDto(String oldValue, String newValue, UUID uuid) {
        this.serviceLabelMappingId = new ServiceLabelMappingDto(uuid);
        creationDate = OffsetDateTime.now();
        this.newValue = newValue;
        this.oldValue = oldValue;
    }



}
