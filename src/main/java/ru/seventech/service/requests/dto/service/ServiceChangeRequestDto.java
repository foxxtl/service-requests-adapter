package ru.seventech.service.requests.dto.service;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import ru.seventech.service.requests.dto.OrgDto;
import ru.seventech.service.requests.dto.ServiceChangeRequestSearchDto;
import ru.seventech.service.requests.dto.ServiceRequestStatusDto;
import ru.seventech.service.requests.dto.UserProfileDto;
import ru.seventech.service.requests.dto.annotation.Uuidable;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Getter
@Setter
@JsonIgnoreProperties(ignoreUnknown = true)
@Schema(description = "DTO для справочника service_change_request")
public class ServiceChangeRequestDto extends ServiceChangeRequestSearchDto {

    @NotNull
    private OrgDto orgProviderId;

    @NotNull
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss.SSSZ")
    private OffsetDateTime createDate;

    @NotNull
    private Integer startVersion;

    private Integer nextVersion;

    private LocalDate finishDate;

    private LocalDate sendToRecDate;

    private List<ServiceChangesDto> serviceChanges;

    private List<HistoryDto> history;


    @Getter
    @Setter
    public static class HistoryDto implements Uuidable {

        private UUID document;
        private UUID uuid;
        private String comment;
        private UserProfileDto userId;
        private ServiceRequestStatusDto statusId;

        @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss.SSSZ")
        private OffsetDateTime statusDate;
    }

    @Getter
    @Setter
    public static class ServiceChangesDto implements Uuidable {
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

}
