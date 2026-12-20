package ru.seventech.service.requests.dto.api;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Getter
@Setter
public class NoticeRequestDto {

    @Schema(description = "Массив uuid услуг")
    @NotEmpty(message = "Не выбрана ни одна услуга")
    private List<UUID> serviceUuids;

    @NotBlank
    @Schema(description = "Текст уведомления")
    private String noticeText;

    @Schema(description = "Дата, на которую подтверждена актуальность услуги")
    private LocalDate actualizeDate;
}
