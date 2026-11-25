package ru.seventech.service.requests.dto.service;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import ru.seventech.service.requests.dto.OrgDto;
import ru.seventech.service.requests.dto.ServiceChangeRequestSearchDto;
import ru.seventech.service.requests.dto.annotation.NotFetch;
import ru.seventech.service.requests.dto.annotation.Uuidable;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.Objects;
import java.util.UUID;

@Getter
@Setter
@JsonIgnoreProperties(ignoreUnknown = true)
@Schema(description = "DTO для справочника service_change_request")
public class ServiceChangeRequestDto extends ServiceChangeRequestSearchDto {

    @NotNull
    private OrgDto orgProviderId;

    @NotNull
    private OffsetDateTime createDate;

    @NotNull
    private Integer startVersion;

    private Integer nextVersion;

    private LocalDate finishDate;

    private LocalDate sendToRecDate;


//    @NotFetch
//    @JsonIgnore
//    public UUID getServiceUuid() {
//        return Objects.nonNull(serviceId) ? serviceId.getUuid() : null;
//    }
}
