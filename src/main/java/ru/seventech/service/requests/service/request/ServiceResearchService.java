package ru.seventech.service.requests.service.request;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.web.client.RestTemplate;
import ru.seventech.basetemplate.util.BaseSecurityHelper;
import ru.seventech.service.requests.dto.ItemSearchRequestDto;
import ru.seventech.service.requests.dto.SaveChangesDto;
import ru.seventech.service.requests.dto.ServiceActionLogDto;
import ru.seventech.service.requests.dto.ServiceChangeRequestSimpleDto;
import ru.seventech.service.requests.dto.ServiceChangesDto;
import ru.seventech.service.requests.dto.cache.SearchServiceCacheKey;
import ru.seventech.service.requests.dto.enums.CatalogNames;
import ru.seventech.service.requests.dto.mdm.CatalogItemDTO;
import ru.seventech.service.requests.dto.mdm.PageResponse;
import ru.seventech.service.requests.dto.service.ServiceChangeRequestDto;
import ru.seventech.service.requests.dto.service.ServiceDto;
import ru.seventech.service.requests.dto.service.ServiceReqAddValuesDto;
import ru.seventech.service.requests.dto.service.ServiceSearchDto;
import ru.seventech.service.requests.dto.service.fields.PortalEku;
import ru.seventech.service.requests.service.BaseService;
import ru.seventech.service.requests.service.mdm.MdmApiService;
import ru.seventech.service.requests.service.mdm.SearchService;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ObjectNode;

import java.time.Duration;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.BinaryOperator;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Service
public class ServiceResearchService extends BaseService {

    private final SearchService searchService;
    private final MdmApiService mdmApiService;

    private final Cache<SearchServiceCacheKey, PageResponse<ServiceSearchDto>> serviceSearchCache;
    private final Cache<UUID, ServiceDto> serviceItemCache;

    private final PageRequest MAX_PAGE_SIZE = PageRequest.ofSize(1000);

    public ServiceResearchService(BaseSecurityHelper securityHelper, RestTemplate rest, SearchService searchService, MdmApiService mdmApiService,
                                  @Value("${cache.search.time-to-live}") Duration timeToLive,
                                  @Value("${cache.search.capacity}") int capacity) {
        super(securityHelper, rest);
        this.searchService = searchService;
        this.mdmApiService = mdmApiService;
        this.serviceSearchCache = Caffeine.newBuilder().expireAfterWrite(timeToLive).maximumSize(capacity).build();
        this.serviceItemCache = Caffeine.newBuilder().expireAfterWrite(timeToLive).maximumSize(capacity).build();
    }

    public ServiceDto getItem(UUID uuid) {
//        ServiceDto cacheResult = serviceItemCache.getIfPresent(uuid);
//        if (Objects.nonNull(cacheResult)) {
//            return cacheResult;
//        }

        ServiceDto response = searchService.getServiceItem(uuid, ServiceDto.class, 1, 2);
        if (requiredUserOrgFilter() && !Objects.equals(response.getOrgUuid(), getUserOrgId())) {
            throw new AccessDeniedException("Запрашиваемая запись не принадлежит организации");
        }

        mapServiceActionLog(uuid, response);
        mapReqAddValues(List.of(response), null);
        mapServiceChangeRequest(response);

        serviceItemCache.put(uuid, response);
        return response;
    }

    public PageResponse<ServiceSearchDto> search(ItemSearchRequestDto requestDto, Pageable pageable) {
//        PageResponse<ServiceSearchDto> cacheResult = serviceSearchCache.getIfPresent(new SearchServiceCacheKey(requestDto, pageable));
//        if (Objects.nonNull(cacheResult)) {
//            return cacheResult;
//        }

        Set<UUID> serviceIdList = null;
        PageResponse<ServiceSearchDto> serviceList = new PageResponse<>();
        List<ServiceReqAddValuesDto> reqAddValuesList = new ArrayList<>();

        boolean hasServiceFilter = !CollectionUtils.isEmpty(requestDto.getServiceFilter());
        boolean hasReqAddValuesFilter = !CollectionUtils.isEmpty(requestDto.getReqAddValuesFilter());
        boolean hasChangeRequestFilter = !CollectionUtils.isEmpty(requestDto.getChangeRequestFilter());
        boolean hasAnyFilter = hasServiceFilter || hasReqAddValuesFilter || hasChangeRequestFilter;

        if (hasReqAddValuesFilter) {
            reqAddValuesList = searchService.searchServiceReqAddValues(requestDto.getReqAddValuesFilter(), MAX_PAGE_SIZE, 1, 1).getContent();

            if (CollectionUtils.isEmpty(reqAddValuesList)) {
                saveToCache(requestDto, serviceList, pageable);
                return serviceList;
            }
            serviceIdList = reqAddValuesList.stream().map(ServiceReqAddValuesDto::getServiceUuid).collect(Collectors.toSet());
        }

        Map<UUID, ServiceChangeRequestSimpleDto> serviceChangeRequestMap = searchServiceChangeRequestSimpleDto(requestDto.getChangeRequestFilter(), serviceIdList);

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
        serviceList = searchService.searchServices(serviceFilter, pageable, ServiceSearchDto.class, 1, 0);

        if (CollectionUtils.isEmpty(serviceList.getContent())) {
            saveToCache(requestDto, serviceList, pageable);
            return serviceList;
        }
        sortResult(serviceList.getContent(), pageable);
        mapReqAddValues(serviceList.getContent(), reqAddValuesList);
        serviceList.getContent().forEach(service -> service.setServiceChangeRequest(serviceChangeRequestMap.get(service.getUuid())));
        saveToCache(requestDto, serviceList, pageable);
        return serviceList;
    }

    private Map<UUID, ServiceChangeRequestSimpleDto> searchServiceChangeRequestSimpleDto(Map<String, Object> changeRequestFilter, Set<UUID> serviceIdList) {
        Map<String, Object> filter = getChangeRequestFilter(changeRequestFilter, serviceIdList);
        // Много записей, которые могут принадлежать одной услуге
        List<ServiceChangeRequestSimpleDto> serviceChangeRequestList = searchService.searchServiceChangeRequest(filter, null, ServiceChangeRequestSimpleDto.class, 1, 0).getContent();

        Map<UUID, ServiceChangeRequestSimpleDto> collect = coll(serviceChangeRequestList);
        serviceChangeRequestList.forEach(serviceChangeRequest -> serviceChangeRequest.setServiceId(null));
        return collect;
    }

    /**
     * Из всех найденных запросов по услугам, метод отбирает самый свежий запрос по каждой услуге.
     */
    private <T extends ServiceChangeRequestSimpleDto> Map<UUID, T> coll(List<T> serviceChangeRequestList) {
        Comparator<ServiceChangeRequestSimpleDto> dateComparator = Comparator.comparing(
                ServiceChangeRequestSimpleDto::getCurrentStatusDate,
                Comparator.nullsFirst(Comparator.naturalOrder())
        );

        // Комбинируем по UUID услуги и последнему запросу
        return serviceChangeRequestList.stream()
                .collect(Collectors.toMap(
                        T::getServiceUuid,
                        Function.identity(),
                        BinaryOperator.maxBy(dateComparator)
                ));
    }

    private void saveToCache(ItemSearchRequestDto requestDto, PageResponse<ServiceSearchDto> response, Pageable pageable) {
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

        OffsetDateTime todayWorkDay = OffsetDateTime.now(ZoneId.of("Europe/Moscow")).plusHours(0)
                .with(LocalTime.of(9, 0));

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

    private void mapReqAddValues(List<ServiceSearchDto> serviceList, List<ServiceReqAddValuesDto> reqAddValuesList) {
        if (!CollectionUtils.isEmpty(serviceList)) {
            List<UUID> serviceIds = serviceList.stream().map(ServiceSearchDto::getUuid).toList();
            if (CollectionUtils.isEmpty(reqAddValuesList)) {
                reqAddValuesList = searchService.searchServiceReqAddValues(Map.of("serviceId_in", serviceIds), Pageable.ofSize(1), 1, 0).getContent();
            }
            Map<UUID, ServiceReqAddValuesDto> providerMap = reqAddValuesList.stream().collect(Collectors.toMap(ServiceReqAddValuesDto::getServiceUuid, item -> item));
            serviceList.forEach(service -> service.setServiceReqAddValues(providerMap.get(service.getUuid())));
        }
    }

    private void mapServiceChangeRequest(ServiceDto serviceDto) {
        // Много записей, которые могут принадлежать одной услуге
        List<ServiceChangeRequestDto> serviceChangeRequestList = searchService.searchServiceChangeRequest(Map.of("serviceId_in", serviceDto.getUuid()), MAX_PAGE_SIZE, ServiceChangeRequestDto.class, 1, 2).getContent();
        Map<UUID, ServiceChangeRequestDto> changeReqMap = coll(serviceChangeRequestList);
        serviceDto.setServiceChangeRequest(changeReqMap.get(serviceDto.getUuid()));
    }

    private void mapServiceActionLog(UUID serviceId, ServiceDto serviceDto) {
        List<ServiceActionLogDto> serviceActionLog = searchService.searchServiceActionLog(Map.of("serviceId", serviceId),
                MAX_PAGE_SIZE, 0, 0).getContent();
//        serviceDto.setServiceActionsLog(serviceActionLog);
    }

    private void sortResult(List<ServiceSearchDto> serviceList, Pageable pageable) {
        if (CollectionUtils.isEmpty(serviceList) || pageable.getSort().isUnsorted()) {
            return;
        }

        Comparator<ServiceSearchDto> comparator = null;

        for (Sort.Order order : pageable.getSort()) {
            Comparator<ServiceSearchDto> currentComparator = getComparatorForProperty(order.getProperty());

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

    private Comparator<ServiceSearchDto> getComparatorForProperty(String property) {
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
            case "currentStatusId" ->
                    Comparator.comparing(ServiceSearchDto::getServiceRequestStatus, Comparator.nullsLast(Comparator.naturalOrder()));
            case "recEmployeeId" ->
                    Comparator.comparing(ServiceSearchDto::getRecEmployeeFullName, Comparator.nullsLast(Comparator.naturalOrder()));
            default -> null;
        };
    }




}
