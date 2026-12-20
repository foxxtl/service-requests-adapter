package ru.seventech.service.requests.dto.service_change_request;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import ru.seventech.service.requests.dto.OrgDto;
import ru.seventech.service.requests.dto.service_change_request.fields.ServiceRequestStatusDto;
import ru.seventech.service.requests.dto.UserProfileDto;
import ru.seventech.service.requests.dto.annotation.NotFetch;
import ru.seventech.service.requests.dto.annotation.Uuidable;
import ru.seventech.service.requests.dto.service.ServiceCommonDto;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.Objects;
import java.util.UUID;

@Getter
@Setter
@Schema(description = "DTO справочника service_change_request")
@JsonIgnoreProperties(ignoreUnknown = true)
public class ServiceChangeRequestCommonDto implements Uuidable {

    private UUID uuid;

    @NotNull
    private OrgDto orgProviderId;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
    private LocalDate sendToRecDate;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
    private LocalDate finishDate;

    private int startVersion;

    @NotNull
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss.SSSZ")
    private OffsetDateTime createDate;

    @NotBlank
    private String requestNumber;

    private UserProfileDto recEmployeeId;

    @NotNull
    private ServiceRequestStatusDto currentStatusId;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
    private LocalDate currentStatusDate;

    @NotNull
//    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY, value = "serviceId")
    private ServiceCommonDto serviceId;

    @NotFetch
    @JsonIgnore
    public UUID getServiceUuid() {
        return serviceId.getUuid();
    }

    @NotFetch
    @JsonIgnore
    public String getRecEmployeeFullName() {
        return Objects.nonNull(recEmployeeId) ? recEmployeeId.getFullName() : "";
    }

}
