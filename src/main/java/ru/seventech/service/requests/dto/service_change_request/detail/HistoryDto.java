package ru.seventech.service.requests.dto.service_change_request.detail;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import ru.seventech.service.requests.dto.api.HistoryRequestDto;
import ru.seventech.service.requests.dto.service_change_request.fields.ServiceRequestStatusDto;
import ru.seventech.service.requests.dto.annotation.Uuidable;
import ru.seventech.service.requests.dto.CatalogItemDTO;

import java.time.OffsetDateTime;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class HistoryDto implements Uuidable {

    private UUID uuid;

    private UUID document;

    private String comment;

    private CatalogItemDTO userId;

    @NotNull
    private ServiceRequestStatusDto statusId;

    @NotNull
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss.SSSZ")
    private OffsetDateTime statusDate;

    public HistoryDto(HistoryRequestDto requestDto, UUID statusUuid, UUID userUuid) {
        comment = requestDto.getComment();
        statusDate = OffsetDateTime.now();
        document = requestDto.getDocument();
        userId = new CatalogItemDTO(userUuid);
        statusId = new ServiceRequestStatusDto(statusUuid);
    }
}
