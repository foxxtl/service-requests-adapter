package ru.seventech.service.requests.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import ru.seventech.service.requests.dto.service.ServiceDto;

import java.util.List;

@Getter
@Setter
public class SaveChangesDto {

    @NotNull
    private ServiceDto oldValue;

    @NotNull
    private ServiceDto newValue;
}
