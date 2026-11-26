package ru.seventech.service.requests.service.request;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.web.client.RestTemplate;
import ru.seventech.basetemplate.util.BaseSecurityHelper;
import ru.seventech.service.requests.dto.ItemSearchRequestDto;
import ru.seventech.service.requests.dto.ServiceChangeRequestSearchDto;
import ru.seventech.service.requests.dto.cache.SearchServiceCacheKey;
import ru.seventech.service.requests.dto.mdm.PageResponse;
import ru.seventech.service.requests.dto.service.ServiceChangeRequestDto;
import ru.seventech.service.requests.dto.service.ServiceDto;
import ru.seventech.service.requests.dto.service.ServiceReqAddValuesDto;
import ru.seventech.service.requests.dto.service.ServiceSearchDto;
import ru.seventech.service.requests.dto.service.fields.PortalEku;
import ru.seventech.service.requests.service.BaseService;
import ru.seventech.service.requests.service.mdm.SearchService;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.BinaryOperator;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Service
public class ServiceResearchService extends BaseService {

    private final SearchService searchService;

    private final Cache<SearchServiceCacheKey, PageResponse<ServiceSearchDto<ServiceChangeRequestSearchDto>>> serviceSearchCache;
    private final Cache<UUID, ServiceDto> serviceItemCache;

    public ServiceResearchService(BaseSecurityHelper securityHelper, RestTemplate rest, SearchService searchService,
                                  @Value("${cache.search.time-to-live}") Duration timeToLive,
                                  @Value("${cache.search.capacity}") int capacity) {
        super(securityHelper, rest);
        this.searchService = searchService;
        this.serviceSearchCache = Caffeine.newBuilder().expireAfterWrite(timeToLive).maximumSize(capacity).build();
        this.serviceItemCache = Caffeine.newBuilder().expireAfterWrite(timeToLive).maximumSize(capacity).build();
    }

    public ServiceDto getItem(UUID uuid) {
        ServiceDto cacheResult = serviceItemCache.getIfPresent(uuid);
        if (Objects.nonNull(cacheResult)) {
            return cacheResult;
        }

        ServiceDto response = searchService.getServiceItem(uuid);
        if (requiredUserOrgFilter() && !Objects.equals(response.getOrgUuid(), getUserOrgId())) {
            throw new AccessDeniedException("Запрашиваемая запись не принадлежит организации");
        }

        List<ServiceReqAddValuesDto> serviceReqAddValues = searchService.searchServiceReqAddValues(Map.of("serviceId", response.getUuid()));
        if (!CollectionUtils.isEmpty(serviceReqAddValues)) {
            response.setServiceReqAddValues(serviceReqAddValues.get(0));
        }

        List<ServiceChangeRequestDto> serviceChangeRequestList = searchServiceChangeRequestItems(response.getUuid());
        response.setServiceChangeRequest(serviceChangeRequestList);
        serviceItemCache.put(uuid, response);
        return response;
    }

    public PageResponse<ServiceSearchDto<ServiceChangeRequestSearchDto>> search(ItemSearchRequestDto requestDto, Pageable pageable) {
        PageResponse<ServiceSearchDto<ServiceChangeRequestSearchDto>> cacheResult = serviceSearchCache.getIfPresent(new SearchServiceCacheKey(requestDto, pageable));
        if (Objects.nonNull(cacheResult)) {
            return cacheResult;
        }

        Set<UUID> serviceIdList = null;
        PageResponse<ServiceSearchDto<ServiceChangeRequestSearchDto>> serviceList = new PageResponse<>();
        List<ServiceReqAddValuesDto> reqAddValuesList = new ArrayList<>();

        boolean hasServiceFilter = !CollectionUtils.isEmpty(requestDto.getServiceFilter());
        boolean hasReqAddValuesFilter = !CollectionUtils.isEmpty(requestDto.getReqAddValuesFilter());
        boolean hasChangeRequestFilter = !CollectionUtils.isEmpty(requestDto.getChangeRequestFilter());
        boolean hasAnyFilter = hasServiceFilter || hasReqAddValuesFilter || hasChangeRequestFilter;

        if (hasReqAddValuesFilter) {
            reqAddValuesList = searchService.searchServiceReqAddValues(requestDto.getReqAddValuesFilter());

            if (CollectionUtils.isEmpty(reqAddValuesList)) {
                saveToCache(requestDto, serviceList, pageable);
                return serviceList;
            }
            serviceIdList = reqAddValuesList.stream().map(ServiceReqAddValuesDto::getServiceUuid).collect(Collectors.toSet());
        }

        Map<UUID, ServiceChangeRequestSearchDto> serviceChangeRequestMap = searchServiceChangeRequest(requestDto.getChangeRequestFilter(), serviceIdList);

        // Если передан hasChangeRequestFilter, используем результат запроса для фильтрации выборки
        if (hasChangeRequestFilter) {
            Set<UUID> providerServiceIds = serviceChangeRequestMap.keySet();
            if (CollectionUtils.isEmpty(serviceIdList)) {
                serviceIdList = providerServiceIds;
            } else {
                serviceIdList.retainAll(providerServiceIds);
                if (serviceIdList.isEmpty()) {
                    saveToCache(requestDto, serviceList, pageable);
                    return serviceList;
                }
            }
        }

        Map<String, Object> serviceFilter = getServiceFilter(requestDto.getServiceFilter(), hasAnyFilter, serviceIdList);
        serviceList = searchService.searchServices(serviceFilter, pageable);

        if (CollectionUtils.isEmpty(serviceList.getContent())) {
            saveToCache(requestDto, serviceList, pageable);
            return serviceList;
        }
        sortResult(serviceList.getContent(), pageable);
        mapReqAddValues(serviceList.getContent(), reqAddValuesList);
        mapProviderField(serviceList.getContent(), serviceChangeRequestMap);
        saveToCache(requestDto, serviceList, pageable);
        return serviceList;
    }

    private List<ServiceChangeRequestDto> searchServiceChangeRequestItems(UUID serviceId) {
        Map<String, Object> filter = Map.of("serviceId_in", serviceId);
        // Много записей, которые могут принадлежать одной услуге
        List<ServiceChangeRequestDto> serviceChangeRequestList = searchService.searchServiceChangeRequest(filter);

        return CollectionUtils.isEmpty(serviceChangeRequestList) ? Collections.emptyList() : serviceChangeRequestList;
    }

    private Map<UUID, ServiceChangeRequestSearchDto> searchServiceChangeRequest(Map<String, Object> changeRequestFilter, Set<UUID> serviceIdList) {
        Map<String, Object> filter = getChangeRequestFilter(changeRequestFilter, serviceIdList);
        // Много записей, которые могут принадлежать одной услуге
        List<ServiceChangeRequestSearchDto> serviceChangeRequestList = searchService.searchServiceChangeRequestSearch(filter, null).getContent();

        Comparator<ServiceChangeRequestSearchDto> dateComparator = Comparator.comparing(
                ServiceChangeRequestSearchDto::getCurrentStatusDate,
                Comparator.nullsFirst(Comparator.naturalOrder())
        );

        // Комбинируем по UUID услуги и последнему запросу
        Map<UUID, ServiceChangeRequestSearchDto> collect = serviceChangeRequestList.stream()
                .collect(Collectors.toMap(
                        ServiceChangeRequestSearchDto::getServiceUuid,
                        Function.identity(),
                        BinaryOperator.maxBy(dateComparator)
                ));
        serviceChangeRequestList.forEach(serviceChangeRequest -> serviceChangeRequest.setServiceId(null));
        return collect;
    }

    private void saveToCache(ItemSearchRequestDto requestDto, PageResponse<ServiceSearchDto<ServiceChangeRequestSearchDto>> response, Pageable pageable) {
        serviceSearchCache.put(new SearchServiceCacheKey(requestDto, pageable), response);
    }

    private Map<String, Object> getChangeRequestFilter(Map<String, Object> serviceChangeReqFilter, Set<UUID> serviceIdList) {
        HashMap<String, Object> filter = CollectionUtils.isEmpty(serviceChangeReqFilter) ? new HashMap<>() : new HashMap<>(serviceChangeReqFilter);
        if (!CollectionUtils.isEmpty(serviceIdList)) {
            filter.put("serviceId_in", serviceIdList);
        }
        return filter;
    }

    private Map<String, Object> getServiceFilter(Map<String, Object> serviceFilter, boolean hasAnyFilter, Set<UUID> serviceIdList) {
        HashMap<String, Object> filter = CollectionUtils.isEmpty(serviceFilter) ? new HashMap<>() : new HashMap<>(serviceFilter);

        if (requiredUserOrgFilter()) {
            filter.put("orgId", getUserOrgId());
        }
        if (!hasAnyFilter) {
            filter.put("publicPortalEKU_in", List.of(PortalEku.READY.getId(), PortalEku.PUBLISH.getId()));
        }
        if (!CollectionUtils.isEmpty(serviceIdList)) {
            filter.put("uuid_in", serviceIdList);
        }
        return filter;
    }

    private void mapReqAddValues(List<ServiceSearchDto<ServiceChangeRequestSearchDto>> serviceList, List<ServiceReqAddValuesDto> reqAddValuesList) {
        if (!CollectionUtils.isEmpty(serviceList)) {
            List<UUID> serviceIds = serviceList.stream().map(ServiceSearchDto::getUuid).toList();
            if (CollectionUtils.isEmpty(reqAddValuesList)) {
                reqAddValuesList = searchService.searchServiceReqAddValues(Map.of("serviceId_in", serviceIds));
            }
            Map<UUID, ServiceReqAddValuesDto> providerMap = reqAddValuesList.stream().collect(Collectors.toMap(ServiceReqAddValuesDto::getServiceUuid, item -> item));
            serviceList.forEach(service -> service.setServiceReqAddValues(providerMap.get(service.getUuid())));
        }
    }

    private void mapProviderField(List<ServiceSearchDto<ServiceChangeRequestSearchDto>> serviceList, Map<UUID, ServiceChangeRequestSearchDto> serviceChangeRequestMap) {
        serviceList.forEach(service ->
                service.setServiceChangeRequest(
                        Optional.ofNullable(serviceChangeRequestMap.get(service.getUuid()))
                                .map(List::of)
                                .orElseGet(List::of)
                )
        );
    }

    private void sortResult(List<ServiceSearchDto<ServiceChangeRequestSearchDto>> serviceList, Pageable pageable) {
        if (CollectionUtils.isEmpty(serviceList) || pageable.getSort().isUnsorted()) {
            return;
        }

        Comparator<ServiceSearchDto<ServiceChangeRequestSearchDto>> comparator = null;

        for (Sort.Order order : pageable.getSort()) {
            Comparator<ServiceSearchDto<ServiceChangeRequestSearchDto>> currentComparator = getComparatorForProperty(order.getProperty());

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

    private Comparator<ServiceSearchDto<ServiceChangeRequestSearchDto>> getComparatorForProperty(String property) {
        return switch (property) {
            case "productName" ->
                    Comparator.comparing(ServiceSearchDto::getProductName, Comparator.nullsLast(Comparator.naturalOrder()));
            case "productNumber" ->
                    Comparator.comparing(ServiceSearchDto::getProductNumber, Comparator.nullsLast(Comparator.naturalOrder()));
            case "orgId" ->
                    Comparator.comparing(ServiceSearchDto::getOrgCaption, Comparator.nullsLast(Comparator.naturalOrder()));
            case "noticeSendDate" ->
                    Comparator.comparing(ServiceSearchDto::getNoticeSendDate, Comparator.nullsLast(Comparator.naturalOrder()));
            case "serviceActualizeDate" ->
                    Comparator.comparing(ServiceSearchDto::getServiceActualizeDate, Comparator.nullsLast(Comparator.naturalOrder()));
            //TODO: Это атрибуты массива. Не ясно как планируется по ним производить фильтрацию.
            case "currentStatusId" -> null;
            case "recEmployeeId" -> null;
            default -> null;
        };
    }

}
