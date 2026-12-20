package ru.seventech.service.requests.dto.api;

import com.fasterxml.jackson.annotation.JsonSetter;
import com.fasterxml.jackson.annotation.Nulls;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.util.Map;

@Getter
@Setter
@EqualsAndHashCode
public class ServiceChangeRequestFilterDto {

    @JsonSetter(nulls = Nulls.SKIP)
    @Schema(description = "Набор фильтров для справочника service_change_request")
    private Map<String, Object> changeRequestFilter;
}
