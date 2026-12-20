package ru.seventech.service.requests.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import ru.seventech.service.requests.dto.annotation.NotFetch;
import ru.seventech.service.requests.dto.annotation.Uuidable;

import java.util.UUID;
@Getter
@Setter
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
@Schema(description = "DTO справочника service_label_mapping")
public class ServiceLabelMappingDto implements Uuidable {

    private UUID uuid;
    private String code;
    private String captionLk;
    private String captionMdm;
    private String tooltipText;
    private String attributeType;

    public ServiceLabelMappingDto(UUID uuid) {
        this.uuid = uuid;
    }

    @NotFetch
    @JsonIgnore
    public boolean isSimpleType(){
        return "text".equals(attributeType) ||
                "boolean".equals(attributeType) ||
                "string".equals(attributeType) ||
                "combobox".equals(attributeType) ||
                "url".equals(attributeType) ||
                "integer".equals(attributeType);
    }
}
