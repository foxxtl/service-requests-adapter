package ru.seventech.service.requests.controller;

import io.swagger.v3.oas.annotations.Operation;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ru.seventech.service.requests.dto.CatalogItemDTO;
import ru.seventech.service.requests.dto.media_service.UploadRequestDto;
import ru.seventech.service.requests.service.media_service.MediaService;

import java.util.Map;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping(value = "/api/v1/file")
public class MediaServiceController {

    private final MediaService mediaService;

    @PostMapping("/get-upload-link")
    @Operation(summary = "Получение временной ссылки на скачивание файла из S3 хранилища")
    public CatalogItemDTO getUploadLink(UploadRequestDto dto) {
        return mediaService.getUploadLink(dto);
    }

    @GetMapping("/download/{uuid}")
    @Operation(summary = "Получение метаданных файла из S3 хранилища")
    public UploadRequestDto getFileMetaInfo(@PathVariable UUID uuid) {
        return mediaService.getFileMetaInfo(uuid);
    }

}
