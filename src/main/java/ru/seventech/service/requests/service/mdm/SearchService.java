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
import ru.seventech.service.requests.dto.ServiceChangeRequestSimpleDto;
import ru.seventech.service.requests.dto.UserProfileDto;
import ru.seventech.service.requests.dto.enums.CatalogNames;
import ru.seventech.service.requests.dto.mdm.CatalogItemDTO;
import ru.seventech.service.requests.dto.mdm.PageResponse;
import ru.seventech.service.requests.dto.service.ServiceChangeRequestDto;
import ru.seventech.service.requests.dto.service.ServiceDto;
import ru.seventech.service.requests.dto.service.ServiceReqAddValuesDto;
import ru.seventech.service.requests.dto.service.ServiceSearchDto;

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

    public List<ServiceChangeRequestDto> searchServiceChangeRequest(Map<String, Object> filter) {
        return mdmApiService.searchCatalogItems(CatalogNames.SERVICE_CHANGE_REQUEST.getOrigin(),
                filter, ServiceChangeRequestDto.class, 2, 2, new ParameterizedTypeReference<>() {
                });
    }

    public List<CatalogItemDTO> searchServiceRequestStatuses(Map<String, Object> filter) {
        return mdmApiService.searchCatalogItems(CatalogNames.SERVICE_REQUEST_STATUSES.getOrigin(),
                filter, CatalogItemDTO.class, 0, 0, new ParameterizedTypeReference<>() {
                });
    }

    public PageResponse<ServiceChangeRequestSimpleDto> searchServiceChangeRequestSimpleDto(Map<String, Object> filter, Pageable pageable) {
        return mdmApiService.searchPageCatalogItems(CatalogNames.SERVICE_CHANGE_REQUEST.getOrigin(),
                filter, pageable, ServiceChangeRequestSimpleDto.class, 2, 2, new ParameterizedTypeReference<>() {
                });
    }

    public ServiceChangeRequestDto getProviderItem(UUID uuid) {
        return mdmApiService.getCatalogItem(CatalogNames.SERVICE_CHANGE_REQUEST.getOrigin(),
                uuid, ServiceChangeRequestDto.class, 2, 2,
                new ParameterizedTypeReference<>() {
                });
    }

    public List<ServiceSearchDto> searchServices(Map<String, Object> filter) {
        return mdmApiService.searchCatalogItems(CatalogNames.SERVICE.getOrigin(),
                filter, ServiceSearchDto.class, 2, 2, new ParameterizedTypeReference<>() {
                });
    }


    public List<UserProfileDto> searchUserProfile(Map<String, Object> filter) {
        return mdmApiService.searchCatalogItems(CatalogNames.USER_PROFILE.getOrigin(),
                filter, UserProfileDto.class, 2, 2, new ParameterizedTypeReference<>() {
                });
    }

    public List<ProviderArmSettingsDto> searchProviderArmSettings(Map<String, Object> filter) {
        return mdmApiService.searchCatalogItems(CatalogNames.SERVICE.getOrigin(),
                filter, ProviderArmSettingsDto.class, 1, 1, new ParameterizedTypeReference<>() {
                });
    }

    public PageResponse<ServiceSearchDto> searchServices(Map<String, Object> filter, Pageable pageable) {
        return mdmApiService.searchPageCatalogItems(CatalogNames.SERVICE.getOrigin(),
                filter, pageable, ServiceSearchDto.class,
                1, 0, new ParameterizedTypeReference<>() {
                });
    }

    public ServiceDto getServiceItem(UUID uuid) {
        return mdmApiService.getCatalogItem(CatalogNames.SERVICE.getOrigin(),
                uuid, ServiceDto.class, 1, 1, new ParameterizedTypeReference<>() {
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
