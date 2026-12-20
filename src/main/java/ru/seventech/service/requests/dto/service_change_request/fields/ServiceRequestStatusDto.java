package ru.seventech.service.requests.dto.service_change_request.fields;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import ru.seventech.service.requests.dto.annotation.Uuidable;

import java.util.UUID;

@Getter
@Setter
@Schema(description = "DTO для справочника service_request_statuses")
@NoArgsConstructor
public class ServiceRequestStatusDto implements Uuidable {

    private UUID uuid;

    private String caption;

    private String code;

    public ServiceRequestStatusDto(UUID uuid) {
        this.uuid = uuid;
    }
}
