package ru.seventech.service.requests.service.mdm;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import ru.seventech.basetemplate.error.NotFoundException;
import ru.seventech.service.requests.dto.CatalogItemDTO;
import ru.seventech.service.requests.dto.NoticeTemplate;
import ru.seventech.service.requests.dto.ProviderArmSettingsDto;
import ru.seventech.service.requests.dto.ServiceActionLogDto;
import ru.seventech.service.requests.dto.ServiceLabelMappingDto;
import ru.seventech.service.requests.dto.UserProfileDto;
import ru.seventech.service.requests.dto.api.PageResponse;
import ru.seventech.service.requests.dto.enums.CatalogNames;
import ru.seventech.service.requests.dto.service.ServiceReqAddValuesDto;
import ru.seventech.service.requests.dto.service_change_request.ServiceChangeRequestDto;
import ru.seventech.service.requests.dto.service_change_request.fields.ServiceRequestStatusDto;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Supplier;

@Slf4j
@Service
@RequiredArgsConstructor
public class SearchService {

    private final MdmApiService mdmApiService;

    public <T> PageResponse<T> searchServices(Map<String, Object> filter, Pageable pageable, Class<T> responseType, int deepRefs, int deepDetails) {
        return mdmApiService.searchCatalogItems(CatalogNames.SERVICE.getOrigin(), filter, pageable, responseType, deepRefs, deepDetails);
    }

    public <T> T getServiceItem(UUID uuid, Class<T> responseType, int deepRefs, int deepDetails) {
        return mdmApiService.getCatalogItem(CatalogNames.SERVICE.getOrigin(), uuid, responseType, deepRefs, deepDetails);
    }

    public <T> T getServiceItemByVersion(UUID uuid, int versionId, Class<T> responseType, int deepRefs, int deepDetails) {
        return mdmApiService.getCatalogItemByVersion(CatalogNames.SERVICE.getOrigin(), uuid, versionId, responseType, deepRefs, deepDetails);
    }

    public PageResponse<ServiceChangeRequestDto> searchServiceChangeRequest(Map<String, Object> filter, Pageable pageable, int deepRefs, int deepDetails) {
        return mdmApiService.searchCatalogItems(CatalogNames.SERVICE_CHANGE_REQUEST.getOrigin(), filter, pageable, ServiceChangeRequestDto.class, deepRefs, deepDetails);
    }

    public ServiceChangeRequestDto getServiceChangeRequestItem(UUID uuid, int deepRefs, int deepDetails) {
        return mdmApiService.getCatalogItem(CatalogNames.SERVICE_CHANGE_REQUEST.getOrigin(), uuid, ServiceChangeRequestDto.class, deepRefs, deepDetails);
    }

    public <T> PageResponse<T> getServiceChangeReqDetail(UUID uuid, String detailIdentifier, Pageable pageable, Class<T> responseType, int deepRefs, int deepDetails) {
        return mdmApiService.getAllDetailItems(uuid, CatalogNames.SERVICE_CHANGE_REQUEST.getOrigin(),
                detailIdentifier, pageable, responseType, deepRefs, deepDetails);
    }

    public PageResponse<ServiceRequestStatusDto> searchServiceReqStatuses(Map<String, Object> filter, Pageable pageable, int deepRefs, int deepDetails) {
        return mdmApiService.searchCatalogItems(CatalogNames.SERVICE_REQUEST_STATUSES.getOrigin(), filter, pageable, ServiceRequestStatusDto.class, deepRefs, deepDetails);
    }

    public PageResponse<CatalogItemDTO> searchQuestionnaire(Map<String, Object> filter, Pageable pageable, int deepRefs, int deepDetails) {
        return mdmApiService.searchCatalogItems(CatalogNames.QUESTIONNAIRE.getOrigin(), filter, pageable, CatalogItemDTO.class, deepRefs, deepDetails);
    }

    public CatalogItemDTO getQuestionnaireItem(UUID uuid, int deepRefs, int deepDetails) {
        return mdmApiService.getCatalogItem(CatalogNames.QUESTIONNAIRE.getOrigin(), uuid, CatalogItemDTO.class, deepRefs, deepDetails);
    }

    public ServiceRequestStatusDto getServiceReqStatus(Map<String, Object> filter) {
        List<ServiceRequestStatusDto> statuses = mdmApiService.searchCatalogItems(CatalogNames.SERVICE_REQUEST_STATUSES.getOrigin(),
                filter, Pageable.ofSize(1), ServiceRequestStatusDto.class, 0, 0).getContent();
        return getFirstOrThrowEx(statuses, () -> new NotFoundException("В справочнике service_request_statuses не найден статус по фильтру: ", filter.toString()));
    }

    public PageResponse<UserProfileDto> searchUserProfile(Map<String, Object> filter, Pageable pageable, int deepRefs, int deepDetails) {
        return mdmApiService.searchCatalogItems(CatalogNames.USER_PROFILE.getOrigin(), filter, pageable, UserProfileDto.class, deepRefs, deepDetails);
    }

    public PageResponse<ServiceLabelMappingDto> searchServiceLabelMapping(Map<String, Object> filter, Pageable pageable, int deepRefs, int deepDetails) {
        return mdmApiService.searchCatalogItems(CatalogNames.SERVICE_LABEL_MAPPING.getOrigin(), filter, pageable, ServiceLabelMappingDto.class, deepRefs, deepDetails);
    }

    public PageResponse<ServiceActionLogDto> searchServiceActionLog(Map<String, Object> filter, Pageable pageable, int deepRefs, int deepDetails) {
        return mdmApiService.searchCatalogItems(CatalogNames.SERVICE_ACTION_LOG.getOrigin(), filter, pageable, ServiceActionLogDto.class, deepRefs, deepDetails);
    }

    public PageResponse<ServiceReqAddValuesDto> searchServiceReqAddValues(Map<String, Object> filter, Pageable pageable, int deepRefs, int deepDetails) {
        return mdmApiService.searchCatalogItems(CatalogNames.SERVICE_REQ_ADD_VALUES.getOrigin(), filter, pageable, ServiceReqAddValuesDto.class, deepRefs, deepDetails);
    }

    public ProviderArmSettingsDto searchProviderArmSetting(Map<String, Object> filter) {
        List<ProviderArmSettingsDto> setting = mdmApiService.searchCatalogItems(CatalogNames.PROVIDER_ARM_SETTINGS.getOrigin(),
                filter, Pageable.ofSize(1), ProviderArmSettingsDto.class, 0, 0).getContent();
        return getFirstOrThrowEx(setting, () -> new NotFoundException("В справочнике provider_arm_settings не найдена настройка по фильтру: ", filter.toString()));
    }

    public NoticeTemplate searchNoticeTemplate(String name) {
        List<NoticeTemplate> template = mdmApiService.searchCatalogItems(CatalogNames.NOTICE_TEMPLATE.getOrigin(),
                Map.of("name", name), Pageable.ofSize(1), NoticeTemplate.class, 0, 0).getContent();
        return getFirstOrThrowEx(template, () -> new NotFoundException("В справочнике notice_template не найден шаблон для отправки email уведомления. name: ", name));
    }

    private <T> T getFirstOrThrowEx(List<T> response, Supplier<? extends RuntimeException> exceptionSupplier) {
        if (CollectionUtils.isEmpty(response) || Objects.isNull(response.get(0))) {
            throw exceptionSupplier.get();
        }
        return response.get(0);
    }

}
