package ru.seventech.service.requests.dto.api;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import ru.seventech.service.requests.dto.service.ServiceDto;

@Getter
@Setter
public class SaveChangesRequestDto {


    private ServiceDto oldValue;

    @NotNull
    private ServiceDto newValue;
}
