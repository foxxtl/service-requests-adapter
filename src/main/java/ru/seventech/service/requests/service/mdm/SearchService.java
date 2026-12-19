package ru.seventech.service.requests.service.mdm;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import ru.seventech.basetemplate.error.NotFoundException;
import ru.seventech.service.requests.dto.NoticeTemplate;
import ru.seventech.service.requests.dto.ProviderArmSettingsDto;
import ru.seventech.service.requests.dto.ServiceActionLogDto;
import ru.seventech.service.requests.dto.ServiceChangesDto;
import ru.seventech.service.requests.dto.ServiceLabelMappingDto;
import ru.seventech.service.requests.dto.ServiceRequestStatusDto;
import ru.seventech.service.requests.dto.UserProfileDto;
import ru.seventech.service.requests.dto.enums.CatalogNames;
import ru.seventech.service.requests.dto.mdm.CatalogItemDTO;
import ru.seventech.service.requests.dto.mdm.PageResponse;
import ru.seventech.service.requests.dto.service.ServiceReqAddValuesDto;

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

    public <T> PageResponse<T> searchServiceChangeRequest(Map<String, Object> filter, Pageable pageable, Class<T> responseType, int deepRefs, int deepDetails) {
        return mdmApiService.searchCatalogItems(CatalogNames.SERVICE_CHANGE_REQUEST.getOrigin(), filter, pageable, responseType, deepRefs, deepDetails);
    }

    public <T> T getServiceChangeRequestItem(UUID uuid, Class<T> responseType, int deepRefs, int deepDetails) {
        return mdmApiService.getCatalogItem(CatalogNames.SERVICE_CHANGE_REQUEST.getOrigin(), uuid, responseType, deepRefs, deepDetails);
    }

    public PageResponse<ServiceChangesDto> getServiceChanges(UUID uuid, Pageable pageable, int deepRefs, int deepDetails) {
        return mdmApiService.getCatalogDetailItems(uuid, CatalogNames.SERVICE_CHANGE_REQUEST.getOrigin(),
                CatalogNames.SERVICE_CHANGES.getOrigin(), pageable, ServiceChangesDto.class, deepRefs, deepDetails);
    }

    public PageResponse<ServiceRequestStatusDto> searchServiceReqStatuses(Map<String, Object> filter, Pageable pageable, int deepRefs, int deepDetails) {
        return mdmApiService.searchCatalogItems(CatalogNames.SERVICE_REQUEST_STATUSES.getOrigin(), filter, pageable, ServiceRequestStatusDto.class, deepRefs, deepDetails);
    }

    public ServiceRequestStatusDto getServiceReqStatus(Map<String, Object> filter, Pageable pageable, int deepRefs, int deepDetails) {
        List<ServiceRequestStatusDto> statuses =  mdmApiService.searchCatalogItems(CatalogNames.SERVICE_REQUEST_STATUSES.getOrigin(),
                filter, pageable, ServiceRequestStatusDto.class, deepRefs, deepDetails).getContent();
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
