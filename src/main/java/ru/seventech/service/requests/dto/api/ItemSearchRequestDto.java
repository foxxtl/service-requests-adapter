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
@EqualsAndHashCode(callSuper = false)
public class ItemSearchRequestDto extends ServiceChangeRequestFilterDto {

    @JsonSetter(nulls = Nulls.SKIP)
    @Schema(description = "Набор фильтров для справочника service")
    private Map<String, Object> serviceFilter;

    @JsonSetter(nulls = Nulls.SKIP)
    @Schema(description = "Набор фильтров для справочника service_req_add_values")
    private Map<String, Object> reqAddValuesFilter;



}
