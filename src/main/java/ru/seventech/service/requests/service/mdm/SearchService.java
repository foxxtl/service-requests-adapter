package ru.seventech.service.requests.service.mdm;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import ru.seventech.basetemplate.error.NotFoundException;
import ru.seventech.service.requests.dto.NoticeTemplate;
import ru.seventech.service.requests.dto.ProviderArmSettingsDto;
import ru.seventech.service.requests.dto.enums.CatalogNames;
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

    public <T> PageResponse<T> searchServices(Map<String, Object> filter, Pageable pageable, Class<T> responseType) {
        return mdmApiService.searchPageCatalogItems(CatalogNames.SERVICE.getOrigin(),
                filter, pageable, responseType,
                2, 2, new ParameterizedTypeReference<>() {
                });
    }

    public <T> T getServiceItem(UUID uuid, Class<T> responseType) {
        return mdmApiService.getCatalogItem(CatalogNames.SERVICE.getOrigin(),
                uuid, responseType, 1, 1, new ParameterizedTypeReference<>() {
                }
        );
    }

    public <T> PageResponse<T> searchServiceChangeRequest(Map<String, Object> filter, Pageable pageable, Class<T> responseType) {
        return mdmApiService.searchPageCatalogItems(CatalogNames.SERVICE_CHANGE_REQUEST.getOrigin(),
                filter, pageable, responseType,
                2, 2, new ParameterizedTypeReference<>() {
                });
    }

    public <T> T getServiceChangeRequestItem(UUID uuid, Class<T> responseType) {
        return mdmApiService.getCatalogItem(CatalogNames.SERVICE_CHANGE_REQUEST.getOrigin(),
                uuid, responseType, 2, 2, new ParameterizedTypeReference<>() {
                }
        );
    }

    public <T> PageResponse<T> searchUserProfile(Map<String, Object> filter, Pageable pageable, Class<T> responseType) {
        return mdmApiService.searchPageCatalogItems(CatalogNames.USER_PROFILE.getOrigin(),
                filter, pageable, responseType,
                2, 2, new ParameterizedTypeReference<>() {
                });
    }

    //TODO: чтобы не тянуть лишние поля, ref deep не хардкодом задавать.
    public List<ProviderArmSettingsDto> searchProviderArmSettings(Map<String, Object> filter) {
        return mdmApiService.searchCatalogItems(CatalogNames.PROVIDER_ARM_SETTINGS.getOrigin(),
                filter, ProviderArmSettingsDto.class, 1, 1, new ParameterizedTypeReference<>() {
                });
    }

    public List<ServiceReqAddValuesDto> searchServiceReqAddValues(Map<String, Object> filter) {
        return mdmApiService.searchCatalogItems(CatalogNames.SERVICE_REQ_ADD_VALUES.getOrigin(),
                filter, ServiceReqAddValuesDto.class, 1, 0, new ParameterizedTypeReference<>() {
                });
    }


    public NoticeTemplate searchNoticeTemplate(String name) {
        List<NoticeTemplate> template = mdmApiService.searchCatalogItems(CatalogNames.NOTICE_TEMPLATE.getOrigin(),
                Map.of("name", name), NoticeTemplate.class, 0, 0, new ParameterizedTypeReference<>() {
                });
        return getFirstOrThrowEx(template, () -> new NotFoundException("В справочнике notice_template не найден шаблон для отправки email уведомления. name: ", name));
    }

    private <T> T getFirstOrThrowEx(List<T> response, Supplier<? extends RuntimeException> exceptionSupplier) {
        if (CollectionUtils.isEmpty(response) || Objects.isNull(response.get(0))) {
            throw exceptionSupplier.get();
        }
        return response.get(0);
    }

}
