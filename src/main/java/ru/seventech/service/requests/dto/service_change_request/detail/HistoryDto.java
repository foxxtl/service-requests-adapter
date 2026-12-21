package ru.seventech.service.requests.dto.service_change_request.detail;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import ru.seventech.service.requests.dto.CatalogItemDTO;
import ru.seventech.service.requests.dto.annotation.Uuidable;
import ru.seventech.service.requests.dto.service_change_request.fields.ServiceRequestStatusDto;

import java.time.OffsetDateTime;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class HistoryDto implements Uuidable {

    private UUID uuid;

    private CatalogItemDTO userId;

    @NotNull
    private ServiceRequestStatusDto statusId;

    @NotNull
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss.SSSZ")
    private OffsetDateTime statusDate;

    public HistoryDto(UUID statusUuid, UUID userUuid) {
        statusDate = OffsetDateTime.now();
        userId = new CatalogItemDTO(userUuid);
        statusId = new ServiceRequestStatusDto(statusUuid);
    }
}
