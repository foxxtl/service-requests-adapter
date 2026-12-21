package ru.seventech.service.requests.dto.service_change_request.detail;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import ru.seventech.service.requests.dto.ServiceLabelMappingDto;
import ru.seventech.service.requests.dto.annotation.Uuidable;

import java.util.UUID;

@AllArgsConstructor
@Getter
@Setter
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
@Schema(description = "DTO для детализации service_change_request")
public class ServiceChangeDto implements Uuidable {

    private UUID uuid;
    private String oldValue;
    private String newValue;
    private ServiceLabelMappingDto serviceLabelMappingId;


    public ServiceChangeDto(String oldValue, String newValue, UUID uuid) {
        this.serviceLabelMappingId = new ServiceLabelMappingDto(uuid);
        this.newValue = newValue;
        this.oldValue = oldValue;
    }


}
