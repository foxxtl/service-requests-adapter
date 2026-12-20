package ru.seventech.service.requests.dto.api;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@Getter
@Setter
public class HistoryRequestDto {

    private UUID document;

    private String comment;

    @NotBlank
    private String statusCode;

}
