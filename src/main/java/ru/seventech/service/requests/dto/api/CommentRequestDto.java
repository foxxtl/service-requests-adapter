package ru.seventech.service.requests.dto.api;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@Getter
@Setter
public class CommentRequestDto {

    private UUID document;

    @NotBlank
    private String comment;

    private Boolean isProvider;

}
