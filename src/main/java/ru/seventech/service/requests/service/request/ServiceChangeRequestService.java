package ru.seventech.service.requests.service.request;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import lombok.extern.slf4j.Slf4j;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.web.client.RestTemplate;
import ru.seventech.basetemplate.util.BaseSecurityHelper;
import ru.seventech.service.requests.dto.OrgDto;
import ru.seventech.service.requests.dto.ServiceActionLogDto;
import ru.seventech.service.requests.dto.ServiceChangeRequestSimpleDto;
import ru.seventech.service.requests.dto.ServiceChangesDto;
import ru.seventech.service.requests.dto.ServiceRequestStatusDto;
import ru.seventech.service.requests.dto.cache.SearchServiceChangeReqCacheKey;
import ru.seventech.service.requests.dto.enums.CatalogNames;
import ru.seventech.service.requests.dto.mdm.CatalogItemDTO;
import ru.seventech.service.requests.dto.mdm.PageResponse;
import ru.seventech.service.requests.dto.service.ServiceChangeRequestDto;
import ru.seventech.service.requests.dto.service.ServiceDto;
import ru.seventech.service.requests.dto.service.ServiceSearchDto;
import ru.seventech.service.requests.service.BaseService;
import ru.seventech.service.requests.service.mdm.MdmApiService;
import ru.seventech.service.requests.service.mdm.SearchService;

import java.time.Duration;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

@Slf4j
@Service
public class ServiceChangeRequestService extends BaseService {

    private final SearchService searchService;
    private final MdmApiService mdmApiService;

    private final Cache<SearchServiceChangeReqCacheKey, PageResponse<ServiceChangeRequestSimpleDto>> serviceSearchCache;
    private final Cache<UUID, ServiceDto> serviceItemCache;

    public ServiceChangeRequestService(BaseSecurityHelper securityHelper, RestTemplate rest, SearchService searchService, MdmApiService mdmApiService,
                                       @Value("${cache.search.time-to-live}") Duration timeToLive,
                                       @Value("${cache.search.capacity}") int capacity) {
        super(securityHelper, rest);
        this.searchService = searchService;
        this.mdmApiService = mdmApiService;
        this.serviceSearchCache = Caffeine.newBuilder().expireAfterWrite(timeToLive).maximumSize(capacity).build();
        this.serviceItemCache = Caffeine.newBuilder().expireAfterWrite(timeToLive).maximumSize(capacity).build();
    }

    /**
     * Метод поиска запроса
     */
    public PageResponse<ServiceChangeRequestSimpleDto> search(Map<String, Object> serviceChangeReqFilter, Pageable pageable) {
        HashMap<String, Object> filter = buildFilter(serviceChangeReqFilter);
        SearchServiceChangeReqCacheKey cacheKey = new SearchServiceChangeReqCacheKey(filter, pageable);
        PageResponse<ServiceChangeRequestSimpleDto> cacheResult = serviceSearchCache.getIfPresent(cacheKey);
        if (Objects.nonNull(cacheResult)) {
            return cacheResult;
        }

        PageResponse<ServiceChangeRequestSimpleDto> result = searchService.searchServiceChangeRequest(filter, pageable, ServiceChangeRequestSimpleDto.class);
        sortResult(result.getContent(), pageable);
        serviceSearchCache.put(cacheKey, result);
        return result;
    }

    /**
     * Метод получения запроса по идентификатору
     */
    public ServiceDto getItem(UUID uuid) {
        ServiceDto cacheResult = serviceItemCache.getIfPresent(uuid);
        if (Objects.nonNull(cacheResult)) {
            return cacheResult;
        }

        ServiceChangeRequestDto serviceChangeReqDto = searchService.getServiceChangeRequestItem(uuid, ServiceChangeRequestDto.class);
        if (requiredUserOrgFilter() && !Objects.equals(serviceChangeReqDto.getServiceId().getOrgId().getUuid(), getUserOrgId())) {
            throw new AccessDeniedException("Запрашиваемая запись не принадлежит организации");
        }
        ServiceDto result = searchService.getServiceItem(serviceChangeReqDto.getServiceId().getUuid(), ServiceDto.class);
        filterChanges(serviceChangeReqDto.getServiceChanges());
        result.setServiceChangeRequest(serviceChangeReqDto);
        serviceItemCache.put(uuid, result);
        return result;
    }

    /**
     * Метод создает запрос и логирует действия
     */
    public CatalogItemDTO create(UUID serviceUuid) {
        ServiceChangeRequestSimpleDto item = createDto(serviceUuid);
        ServiceChangeRequestSimpleDto res = mdmApiService.createCatalogItem(CatalogNames.SERVICE_CHANGE_REQUEST.getOrigin(), item, new ParameterizedTypeReference<>() {
        });

        String author = getDisplayName();
        String actionText = "%s создал запрос №%s".formatted(author, item.getRequestNumber());
        ServiceActionLogDto serviceActionLogDto = new ServiceActionLogDto(author, actionText, serviceUuid);
        mdmApiService.createCatalogItem(CatalogNames.SERVICE_ACTION_LOG.getOrigin(), serviceActionLogDto, new ParameterizedTypeReference<>() {
        });

        return new CatalogItemDTO(res.getUuid());
    }

    private ServiceChangeRequestSimpleDto createDto(UUID serviceUuid) {
        ServiceSearchDto serviceItem = searchService.getServiceItem(serviceUuid, ServiceSearchDto.class);
        CatalogItemDTO statusDto = searchService.searchServiceChangeRequest(Map.of("code", "new"), null, CatalogItemDTO.class).getContent().get(0);
        PageResponse<ServiceChangeRequestSimpleDto> response = searchService.searchServiceChangeRequest(Map.of("serviceId", serviceItem), Pageable.ofSize(1000), ServiceChangeRequestSimpleDto.class);

        ServiceChangeRequestSimpleDto item = new ServiceChangeRequestSimpleDto();
        item.setRequestNumber("%s-%s".formatted(serviceItem.getProductNumber(), response.getTotalElements() + 1));
        item.setOrgProviderId(new OrgDto(getUserOrgId()));
        item.setServiceId(new ServiceSearchDto(serviceUuid));
        item.setCurrentStatusId(new ServiceRequestStatusDto(statusDto.getUuid()));
        item.setCurrentStatusDate(LocalDate.now());
        item.setStartVersion(1);
        return item;
    }

    /**
     * В serviceChanges оставляем только информацию о последнем изменении
     */
    private void filterChanges(List<ServiceChangesDto> serviceChanges) {
        Set<String> seenCodes = new HashSet<>();

        serviceChanges.sort(Comparator.comparing(
                ServiceChangesDto::getCreationDate,
                Comparator.nullsLast(Comparator.reverseOrder())
        ));
        serviceChanges.removeIf(item -> !seenCodes.add(item.getServiceLabelMappingId().getCode()));
    }


    private HashMap<String, Object> buildFilter(Map<String, Object> serviceChangeReqFilter) {
        HashMap<String, Object> filter = CollectionUtils.isEmpty(serviceChangeReqFilter) ? new HashMap<>() : new HashMap<>(serviceChangeReqFilter);
        if (requiredUserOrgFilter()) {
            filter.put("serviceId.orgId", getUserOrgId());
        }
        return filter;
    }

    private void sortResult(List<ServiceChangeRequestSimpleDto> serviceList, Pageable pageable) {
        if (CollectionUtils.isEmpty(serviceList) || pageable.getSort().isUnsorted()) {
            return;
        }

        Comparator<ServiceChangeRequestSimpleDto> comparator = null;

        for (Sort.Order order : pageable.getSort()) {
            Comparator<ServiceChangeRequestSimpleDto> currentComparator = getComparatorForProperty(order.getProperty());

            if (currentComparator != null) {
                if (order.isDescending()) {
                    currentComparator = currentComparator.reversed();
                }

                if (comparator == null) {
                    comparator = currentComparator;
                } else {
                    comparator = comparator.thenComparing(currentComparator);
                }
            }
        }
        if (comparator == null) {
            return;
        }
        serviceList.sort(comparator);
    }

    private Comparator<ServiceChangeRequestSimpleDto> getComparatorForProperty(String property) {
        return switch (property) {
            case "requestNumber" ->
                    Comparator.comparing(ServiceChangeRequestSimpleDto::getRequestNumber, Comparator.nullsLast(Comparator.naturalOrder()));
            case "productName" ->
                    Comparator.comparing((ServiceChangeRequestSimpleDto it) -> it.getServiceId().getProductName(), Comparator.nullsLast(Comparator.naturalOrder()));
            case "productNumber" ->
                    Comparator.comparing((ServiceChangeRequestSimpleDto it) -> it.getServiceId().getProductNumber(), Comparator.nullsLast(Comparator.naturalOrder()));
            case "currentStatusId" ->
                    Comparator.comparing((ServiceChangeRequestSimpleDto it) -> it.getCurrentStatusId().getCaption(), Comparator.nullsLast(Comparator.naturalOrder()));
            case "orgId" ->
                    Comparator.comparing((ServiceChangeRequestSimpleDto it) -> it.getServiceId().getOrgCaption(), Comparator.nullsLast(Comparator.naturalOrder()));
            case "recEmployeeId" ->
                    Comparator.comparing(ServiceChangeRequestSimpleDto::getRecEmployeeFullName, Comparator.nullsLast(Comparator.naturalOrder()));
            case "createDate" ->
                    Comparator.comparing(ServiceChangeRequestSimpleDto::getCreateDate, Comparator.nullsLast(Comparator.naturalOrder()));
            case "finishDate" ->
                    Comparator.comparing(ServiceChangeRequestSimpleDto::getFinishDate, Comparator.nullsLast(Comparator.naturalOrder()));
            default -> null;
        };
    }


}
