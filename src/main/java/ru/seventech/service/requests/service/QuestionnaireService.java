package ru.seventech.service.requests.service;

import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import ru.seventech.service.requests.dto.CatalogItemDTO;
import ru.seventech.service.requests.dto.api.PageResponse;
import ru.seventech.service.requests.dto.enums.CatalogNames;
import ru.seventech.service.requests.service.mdm.MdmApiService;
import ru.seventech.service.requests.service.mdm.SearchService;
import ru.seventech.service.requests.service.media_service.MediaService;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class QuestionnaireService {

    private final MediaService mediaService;
    private final MdmApiService mdmApiService;
    private final SearchService searchService;

    public QuestionnaireService(MediaService mediaService, MdmApiService mdmApiService, SearchService searchService) {
        this.mediaService = mediaService;
        this.mdmApiService = mdmApiService;
        this.searchService = searchService;
    }


    public void questionnaire(List<CatalogItemDTO> dto) {
        List<UUID> filesUUid = dto.stream().map(CatalogItemDTO::getUuid).toList();
        for (UUID uuid : filesUUid) {
            mediaService.getFileMetaInfo(uuid);
        }

        mdmApiService.createCatalogItem(CatalogNames.QUESTIONNAIRE.getOrigin(), dto.getFirst(), CatalogItemDTO.class);
        mediaService.changeStatus(filesUUid.getFirst());
    }

    public PageResponse<CatalogItemDTO> search(Pageable pageable) {
        return searchService.searchQuestionnaire(Map.of(), pageable, 0, 0);
    }

    public CatalogItemDTO getItem(UUID uuid) {
        CatalogItemDTO questionnaire = searchService.getQuestionnaireItem(uuid, 0, 0);
        String link = mediaService.geDownloadLink(questionnaire.getUuid());
        questionnaire.put("downloadLink", link);
        return questionnaire;
    }

    public void deleteItem(UUID uuid) {
        mdmApiService.deleteCatalogItem(uuid, CatalogNames.QUESTIONNAIRE.getOrigin());
        mediaService.delete(uuid);
    }
}
