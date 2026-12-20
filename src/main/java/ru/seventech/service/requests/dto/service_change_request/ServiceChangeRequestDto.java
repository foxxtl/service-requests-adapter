package ru.seventech.service.requests.dto.service_change_request;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;
import ru.seventech.service.requests.dto.service_change_request.detail.HistoryDto;
import ru.seventech.service.requests.dto.service_change_request.detail.ServiceChangesDto;

import java.util.List;

@Getter
@Setter
@JsonIgnoreProperties(ignoreUnknown = true)
@Schema(description = "DTO для справочника service_change_request")
public class ServiceChangeRequestDto extends ServiceChangeRequestCommonDto {


    private Integer nextVersion;

    private List<ServiceChangesDto> serviceChanges;

    private List<HistoryDto> history;
}
