package ru.seventech.service.requests.dto.service;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import ru.seventech.service.requests.dto.annotation.NotFetch;
import ru.seventech.service.requests.dto.mdm.CatalogItemDTO;

import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@Schema(description = "dto справочника service_req_add_values")
public class ServiceReqAddValuesDto {

    private UUID uuid;

    //TODO: не опасно ли это для создания записи
    @NotNull
//    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY, value = "serviceId")
    private CatalogItemDTO serviceId;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
    private LocalDate noticeSendDate;

    private String serviceActualizeRecComment;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
    private LocalDate serviceActualizeDate;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
    private LocalDate serviceActualizeRecDate;

    public ServiceReqAddValuesDto(UUID serviceId) {
        CatalogItemDTO catalogItemDTO = new CatalogItemDTO();
        catalogItemDTO.put("uuid", serviceId);
        this.serviceId = catalogItemDTO;
    }

    @NotFetch
    @JsonIgnore
    public UUID getServiceUuid() {
        return Objects.nonNull(serviceId) ? serviceId.getUuid() : null;
    }

}
