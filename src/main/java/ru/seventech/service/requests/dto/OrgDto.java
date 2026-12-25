package ru.seventech.service.requests.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;
import ru.seventech.service.requests.dto.annotation.Uuidable;

import java.util.UUID;

@Getter
@Setter
@Schema(description = "DTO справочника org")
public class OrgDto implements Uuidable {

    private UUID uuid;
    private String caption;

    @NotBlank
    private String description;

    private String ogrn;

    public OrgDto(UUID uuid) {
        this.uuid = uuid;
    }

}
