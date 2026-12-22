package ru.seventech.service.requests.service.request;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import lombok.extern.slf4j.Slf4j;
import org.apache.logging.log4j.util.Strings;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestTemplate;
import ru.seventech.basetemplate.util.BaseSecurityHelper;
import ru.seventech.service.requests.dto.CatalogItemDTO;
import ru.seventech.service.requests.dto.OrgDto;
import ru.seventech.service.requests.dto.ServiceActionLogDto;
import ru.seventech.service.requests.dto.ServiceLabelMappingDto;
import ru.seventech.service.requests.dto.api.CommentRequestDto;
import ru.seventech.service.requests.dto.api.PageResponse;
import ru.seventech.service.requests.dto.cache.SearchServiceChangeReqCacheKey;
import ru.seventech.service.requests.dto.cache.ServiceByVersionKey;
import ru.seventech.service.requests.dto.enums.CatalogNames;
import ru.seventech.service.requests.dto.service.ServiceCommonDto;
import ru.seventech.service.requests.dto.service.ServiceDto;
import ru.seventech.service.requests.dto.service_change_request.ServiceChangeRequestDto;
import ru.seventech.service.requests.dto.service_change_request.detail.CommentDto;
import ru.seventech.service.requests.dto.service_change_request.detail.HistoryDto;
import ru.seventech.service.requests.dto.service_change_request.detail.ServiceChangeDto;
import ru.seventech.service.requests.dto.service_change_request.fields.ServiceRequestStatusDto;
import ru.seventech.service.requests.service.BaseService;
import ru.seventech.service.requests.service.ServiceChangeRequestService;
import ru.seventech.service.requests.service.mdm.MdmApiService;
import ru.seventech.service.requests.service.mdm.SearchService;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ObjectNode;

import java.time.Duration;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
public class ServiceChangeRequestServiceImpl extends BaseService implements ServiceChangeRequestService {

    private final SearchService searchService;
    private final MdmApiService mdmApiService;
    private final ObjectMapper objectMapper;

    private final String SERVICE_CHANGE_REQUEST = CatalogNames.SERVICE_CHANGE_REQUEST.getOrigin();

    private final Cache<SearchServiceChangeReqCacheKey, PageResponse<ServiceChangeRequestDto>> serviceSearchCache;
    private final Cache<ServiceByVersionKey, ServiceDto> serviceItemCache;


    public ServiceChangeRequestServiceImpl(BaseSecurityHelper securityHelper, RestTemplate rest, SearchService searchService, MdmApiService mdmApiService, ObjectMapper objectMapper,
                                           @Value("${cache.search.time-to-live}") Duration timeToLive,
                                           @Value("${cache.search.capacity}") int capacity) {
        super(securityHelper, rest);
        this.objectMapper = objectMapper;
        this.searchService = searchService;
        this.mdmApiService = mdmApiService;
        this.serviceSearchCache = Caffeine.newBuilder().expireAfterWrite(timeToLive).maximumSize(capacity).build();
        this.serviceItemCache = Caffeine.newBuilder().expireAfterWrite(timeToLive).maximumSize(capacity).build();
    }

    @Override
    public PageResponse<ServiceChangeRequestDto> search(Map<String, Object> serviceChangeReqFilter, Pageable pageable) {
        HashMap<String, Object> filter = buildFilter(serviceChangeReqFilter);
        SearchServiceChangeReqCacheKey cacheKey = new SearchServiceChangeReqCacheKey(filter, pageable);
        PageResponse<ServiceChangeRequestDto> cacheResult = serviceSearchCache.getIfPresent(cacheKey);
        if (Objects.nonNull(cacheResult)) {
            return cacheResult;
        }

        PageResponse<ServiceChangeRequestDto> result = searchService.searchServiceChangeRequest(filter, pageable, 1, 0);
        sortResult(result.getContent(), pageable);
        serviceSearchCache.put(cacheKey, result);
        return result;
    }

    @Override
    public ServiceDto getItem(UUID uuid) {
        ServiceChangeRequestDto serviceChangeReqDto = searchService.getServiceChangeRequestItem(uuid, 2, 2);
        if (isServiceProvider() && !Objects.equals(serviceChangeReqDto.getServiceId().getOrgUuid(), getUserOrgId())) {
            throw new AccessDeniedException("Запрашиваемая запись не принадлежит организации");
        }
        filterChanges(serviceChangeReqDto.getServiceChanges());

        ServiceDto result = getServiceItemByVersion(serviceChangeReqDto.getServiceUuid(), serviceChangeReqDto.getStartVersion());
        result.setServiceChangeRequest(serviceChangeReqDto);
        return result;
    }

    @Override
    public CatalogItemDTO create(UUID serviceUuid) {
        ServiceChangeRequestDto item = buildCreateDto(serviceUuid);
        ServiceChangeRequestDto res = mdmApiService.createCatalogItem(SERVICE_CHANGE_REQUEST, item, ServiceChangeRequestDto.class);

        String actionText = "%s создал запрос №%s".formatted(getDisplayName(), item.getRequestNumber());
        saveActionLog(actionText, serviceUuid);
        return new CatalogItemDTO(res.getUuid());
    }

    @Override
    public void processComment(UUID uuid, CommentRequestDto requestDto) {
        boolean isRecEmployee = isRecEmployee();
        Pageable pageable = PageRequest.of(0, 1, Sort.by(Sort.Order.desc("commentDate")));
        List<CommentDto> comments = searchService.getServiceChangeReqDetail(uuid, CatalogNames.COMMENTS.getOrigin(),
                pageable, CommentDto.class, 0, 0).getContent();

        CommentDto lastComment = CollectionUtils.isEmpty(comments) ? null : comments.getFirst();
        boolean shouldCreate = Objects.isNull(lastComment) || (isRecEmployee != lastComment.getIsFromRec());

        if (shouldCreate) {
            CommentDto newComment = new CommentDto(requestDto, getUserId(), isRecEmployee);
            mdmApiService.createDetailItem(uuid, SERVICE_CHANGE_REQUEST, CatalogNames.COMMENTS.getOrigin(),
                    newComment, CatalogItemDTO.class);
        } else {
            lastComment.update(requestDto);
            mdmApiService.updateDetailItem(uuid, lastComment.getUuid(), SERVICE_CHANGE_REQUEST, CatalogNames.COMMENTS.getOrigin(),
                    lastComment, CatalogItemDTO.class);
        }
    }

    @Override
    public void changeStatus(UUID uuid, String statusCode) {
        ServiceChangeRequestDto serviceChangeReqDto = searchService.getServiceChangeRequestItem(uuid, 1, 0);

        if (serviceChangeReqDto.getCurrentStatusId().getCode().equals(statusCode)) {
            return;
        }
        ServiceRequestStatusDto statusDto = searchService.getServiceReqStatus(Map.of("code", statusCode));

        HistoryDto dto = new HistoryDto(statusDto.getUuid(), getUserId());
        mdmApiService.createDetailItem(uuid, SERVICE_CHANGE_REQUEST, CatalogNames.HISTORY.getOrigin(), dto, CatalogItemDTO.class);

        CatalogItemDTO requestBody = new CatalogItemDTO(Map.of("currentStatusId", statusDto.getUuid(), "currentStatusDate", LocalDate.now()));
        mdmApiService.updateCatalogItem(uuid, SERVICE_CHANGE_REQUEST, requestBody, CatalogItemDTO.class);

        String actionText = "Статус запроса изменен на %s.".formatted(statusDto.getCaption());
        saveActionLog(actionText, serviceChangeReqDto.getServiceUuid());
    }

    @Override
    public void saveChanges(UUID uuid, ServiceDto newServiceDto) {
        List<ServiceChangeDto> requestBody = new ArrayList<>();

        Map<String, Map<String, String>> differences = getDifferences(uuid, newServiceDto);
        Map<String, ServiceChangeDto> serviceChangeRequests = getServiceChangeRequestsMap(uuid);
        Map<String, UUID> labelMappingMap = getLabelMappingsMap(differences);
        // сохраняем изменение, только если изменяемое поле определено в service_label_mapping
        differences.keySet().removeIf(key -> !labelMappingMap.containsKey(key));

        for (Map.Entry<String, Map<String, String>> difference : differences.entrySet()) {
            String fieldOrigin = difference.getKey();
            String oldValue = difference.getValue().get("oldValue");
            String newValue = difference.getValue().get("newValue");

            // существует запрос на изменение поля
            if (serviceChangeRequests.containsKey(fieldOrigin)) {
                ServiceChangeDto changeRequest = serviceChangeRequests.get(fieldOrigin);
                changeRequest.setNewValue(newValue);
                requestBody.add(changeRequest);

                serviceChangeRequests.remove(fieldOrigin);
            } else {
                requestBody.add(new ServiceChangeDto(oldValue, newValue, labelMappingMap.get(fieldOrigin)));
            }
        }
        // Если существующая запись в детализации service_changes не попала в differences, значит old_value и new_value совпали
        // и такой запрос необходимо удалить
        List<UUID> unchangedFields = serviceChangeRequests.values().stream().map(ServiceChangeDto::getUuid).toList();
        requestBody = requestBody.stream().filter(it -> !unchangedFields.contains(it.getUuid())).toList();
        mdmApiService.updateCatalogItem(uuid, SERVICE_CHANGE_REQUEST, Map.of(CatalogNames.SERVICE_CHANGES.getOrigin(), requestBody), CatalogItemDTO.class);
    }

    private ServiceChangeRequestDto buildCreateDto(UUID serviceUuid) {
        ServiceRequestStatusDto statusDto = searchService.getServiceReqStatus(Map.of("code", "new"));
        ServiceCommonDto serviceItem = searchService.getServiceItem(serviceUuid, ServiceCommonDto.class, 0, 0);
        PageResponse<ServiceChangeRequestDto> response = searchService.searchServiceChangeRequest(
                Map.of("serviceId", serviceItem), Pageable.ofSize(1), 0, 0);

        ServiceChangeRequestDto item = new ServiceChangeRequestDto();
        item.setCurrentStatusDate(LocalDate.now());
        item.setStartVersion(serviceItem.getVersion());
        item.setOrgProviderId(new OrgDto(getUserOrgId()));
        item.setServiceId(new ServiceCommonDto(serviceUuid));
        item.setCurrentStatusId(new ServiceRequestStatusDto(statusDto.getUuid()));
        item.setRequestNumber("%s-%s".formatted(serviceItem.getProductNumber(), response.getTotalElements() + 1));
        return item;
    }

    private void saveActionLog(String actionText, UUID serviceUuid) {
        ServiceActionLogDto serviceActionLogDto = new ServiceActionLogDto(getDisplayName(), actionText, serviceUuid);
        mdmApiService.createCatalogItem(CatalogNames.SERVICE_ACTION_LOG.getOrigin(), serviceActionLogDto, ServiceActionLogDto.class);
    }

    /**
     * В serviceChanges оставляем только информацию о последнем изменении
     */
    private void filterChanges(List<ServiceChangeDto> serviceChanges) {
        serviceChanges.forEach(it -> {
            if (!it.getServiceLabelMappingId().isSimpleType()) {
//                it.setOldValue(null);
//                it.setNewValue(null);
            }
        });
    }


    private HashMap<String, Object> buildFilter(Map<String, Object> serviceChangeReqFilter) {
        HashMap<String, Object> filter = CollectionUtils.isEmpty(serviceChangeReqFilter) ? new HashMap<>() : new HashMap<>(serviceChangeReqFilter);
        if (isServiceProvider()) {
            filter.put("serviceId.orgId", getUserOrgId());
        }
        return filter;
    }

    private void sortResult(List<ServiceChangeRequestDto> serviceList, Pageable pageable) {
        if (CollectionUtils.isEmpty(serviceList) || pageable.getSort().isUnsorted()) {
            return;
        }

        Comparator<ServiceChangeRequestDto> comparator = null;

        for (Sort.Order order : pageable.getSort()) {
            Comparator<ServiceChangeRequestDto> currentComparator = getComparatorForProperty(order.getProperty());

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

    private Comparator<ServiceChangeRequestDto> getComparatorForProperty(String property) {
        return switch (property) {
            case "requestNumber" ->
                    Comparator.comparing(ServiceChangeRequestDto::getRequestNumber, Comparator.nullsLast(Comparator.naturalOrder()));
            case "productName" ->
                    Comparator.comparing((ServiceChangeRequestDto it) -> it.getServiceId().getProductName(), Comparator.nullsLast(Comparator.naturalOrder()));
            case "productNumber" ->
                    Comparator.comparing((ServiceChangeRequestDto it) -> it.getServiceId().getProductNumber(), Comparator.nullsLast(Comparator.naturalOrder()));
            case "currentStatusId" ->
                    Comparator.comparing((ServiceChangeRequestDto it) -> it.getCurrentStatusId().getCaption(), Comparator.nullsLast(Comparator.naturalOrder()));
            case "orgId" ->
                    Comparator.comparing((ServiceChangeRequestDto it) -> it.getServiceId().getOrgCaption(), Comparator.nullsLast(Comparator.naturalOrder()));
            case "recEmployeeId" ->
                    Comparator.comparing(ServiceChangeRequestDto::getRecEmployeeFullName, Comparator.nullsLast(Comparator.naturalOrder()));
            case "createDate" ->
                    Comparator.comparing(ServiceChangeRequestDto::getCreateDate, Comparator.nullsLast(Comparator.naturalOrder()));
            case "finishDate" ->
                    Comparator.comparing(ServiceChangeRequestDto::getFinishDate, Comparator.nullsLast(Comparator.naturalOrder()));
            default -> null;
        };
    }


    /**
     * Сравнивает все поля двух объектов serviceDto, связанных с запросом на изменение услуги.
     *
     * @return - Map старых и новых значений, где ключ - origin поля
     */
    public Map<String, Map<String, String>> getDifferences(UUID serviceChangeReqUuid, ServiceDto newServiceValue) {
        ServiceChangeRequestDto serviceChangeReqDto = searchService.getServiceChangeRequestItem(serviceChangeReqUuid, 0, 0);
        ServiceDto startServiceValue = getServiceItemByVersion(serviceChangeReqDto.getServiceUuid(), serviceChangeReqDto.getStartVersion());

        Map<String, Map<String, String>> differences = new HashMap<>();
        ObjectNode newServiceNode = objectMapper.valueToTree(newServiceValue);
        ObjectNode startServiceNode = objectMapper.valueToTree(startServiceValue);

        for (Map.Entry<String, JsonNode> entry : startServiceNode.properties()) {
            String fieldName = entry.getKey();
            JsonNode oldValue = entry.getValue();
            JsonNode newValue = newServiceNode.get(fieldName);

            if (!Objects.equals(oldValue, newValue)) {
                Map<String, String> values = Map.of("oldValue", getStringValue(oldValue), "newValue", getStringValue(newValue));
                differences.put(fieldName, values);
            }
        }
        return differences;
    }

    /**
     * Получаем объект услуги, связанный с запросом по версии.
     */
    private ServiceDto getServiceItemByVersion(UUID serviceUuid, int versionId) {
        ServiceByVersionKey cacheKey = new ServiceByVersionKey(serviceUuid, versionId);
        ServiceDto serviceFromCache = serviceItemCache.getIfPresent(cacheKey);
        if (Objects.nonNull(serviceFromCache)) {
            return serviceFromCache;
        }
        ServiceDto result = searchService.getServiceItemByVersion(serviceUuid, versionId, ServiceDto.class, 1, 2);
        serviceItemCache.put(cacheKey, result);
        return result;
    }


    /**
     * Получение информации из справочника service_label_mapping
     *
     * @param differences изменения между двумя объектами услуг
     * @return {@code Map}, где key - origin поля, value - uuid записи в справочнике
     */
    private Map<String, UUID> getLabelMappingsMap(Map<String, Map<String, String>> differences) {
        if (!differences.isEmpty()) {
            List<ServiceLabelMappingDto> labelMappingList = searchService.searchServiceLabelMapping(Map.of("code_in", differences.keySet()),
                    Pageable.ofSize(differences.size()), 0, 0).getContent();
            return labelMappingList.stream().collect(Collectors.toMap(ServiceLabelMappingDto::getCode, ServiceLabelMappingDto::getUuid));
        }
        return Map.of();
    }

    /**
     * Получение запросов на изменение полей
     *
     * @param uuid идентификатор запроса
     * @return {@code Map}, где key - origin поля, value - запись в детализации service_changes по данному полю
     */
    private Map<String, ServiceChangeDto> getServiceChangeRequestsMap(UUID uuid) {
        List<ServiceChangeDto> changeRequestDto = searchService.getServiceChangeReqDetail(uuid, CatalogNames.SERVICE_CHANGES.getOrigin(),
                Pageable.ofSize(100), ServiceChangeDto.class, 1, 0).getContent();
        return changeRequestDto.stream()
                .collect(Collectors.toMap(it -> it.getServiceLabelMappingId().getCode(), item -> item));
    }

    private String getStringValue(JsonNode value) {
        String res = value.isValueNode() ? value.asString() : value.toString();
        return StringUtils.hasText(res) ? res : Strings.EMPTY;
    }

}
