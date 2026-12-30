package ru.seventech.service.requests.controller;

import io.swagger.v3.oas.annotations.Operation;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ru.seventech.service.requests.dto.CatalogItemDTO;
import ru.seventech.service.requests.dto.api.PageResponse;
import ru.seventech.service.requests.service.QuestionnaireService;
import ru.seventech.service.requests.service.media_service.MediaService;

import java.util.List;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping(value = "/api/v1/questionnaire")
public class QuestionnaireController {

    private final MediaService mediaService;
    private final QuestionnaireService questionnaireService;

    @PostMapping
    @Operation(summary = "Сохранение опросника в МДМ")
    public ResponseEntity<Void> questionnaire(List<CatalogItemDTO> dto) {
        questionnaireService.questionnaire(dto);
        return ResponseEntity.ok().build();
    }

    @GetMapping
    @Operation(summary = "Получение списка опросников с пагинацией")
    public PageResponse<CatalogItemDTO> search(@ParameterObject Pageable pageable) {
        return questionnaireService.search(pageable);
    }

    @GetMapping("/{uuid}")
    @Operation(summary = "Получение опросника")
    public CatalogItemDTO getItem(@PathVariable UUID uuid) {
        return questionnaireService.getItem(uuid);
    }

    @DeleteMapping("/{uuid}")
    @Operation(summary = "Удаление опросника")
    public ResponseEntity<Void> deleteItem(@PathVariable UUID uuid) {
        questionnaireService.deleteItem(uuid);
        return ResponseEntity.ok().build();
    }


}
