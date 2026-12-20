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
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestTemplate;
import ru.seventech.basetemplate.util.BaseSecurityHelper;
import ru.seventech.service.requests.dto.CatalogItemDTO;
import ru.seventech.service.requests.dto.OrgDto;
import ru.seventech.service.requests.dto.ServiceActionLogDto;
import ru.seventech.service.requests.dto.ServiceLabelMappingDto;
import ru.seventech.service.requests.dto.api.HistoryRequestDto;
import ru.seventech.service.requests.dto.api.PageResponse;
import ru.seventech.service.requests.dto.api.SaveChangesRequestDto;
import ru.seventech.service.requests.dto.cache.SearchServiceChangeReqCacheKey;
import ru.seventech.service.requests.dto.enums.CatalogNames;
import ru.seventech.service.requests.dto.service.ServiceCommonDto;
import ru.seventech.service.requests.dto.service.ServiceDto;
import ru.seventech.service.requests.dto.service_change_request.ServiceChangeRequestCommonDto;
import ru.seventech.service.requests.dto.service_change_request.ServiceChangeRequestDto;
import ru.seventech.service.requests.dto.service_change_request.detail.HistoryDto;
import ru.seventech.service.requests.dto.service_change_request.detail.ServiceChangesDto;
import ru.seventech.service.requests.dto.service_change_request.fields.ServiceRequestStatusDto;
import ru.seventech.service.requests.service.BaseService;
import ru.seventech.service.requests.service.mdm.MdmApiService;
import ru.seventech.service.requests.service.mdm.SearchService;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ObjectNode;

import java.time.Duration;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
public class ServiceChangeRequestService extends BaseService {

    private final SearchService searchService;
    private final MdmApiService mdmApiService;
    private final ObjectMapper objectMapper;

    private final String SERVICE_CHANGE_REQUEST = CatalogNames.SERVICE_CHANGE_REQUEST.getOrigin();

    private final Cache<SearchServiceChangeReqCacheKey, PageResponse<ServiceChangeRequestCommonDto>> serviceSearchCache;
    private final Cache<UUID, ServiceDto> serviceItemCache;


    public ServiceChangeRequestService(BaseSecurityHelper securityHelper, RestTemplate rest, SearchService searchService, MdmApiService mdmApiService, ObjectMapper objectMapper,
                                       @Value("${cache.search.time-to-live}") Duration timeToLive,
                                       @Value("${cache.search.capacity}") int capacity) {
        super(securityHelper, rest);
        this.objectMapper = objectMapper;
        this.searchService = searchService;
        this.mdmApiService = mdmApiService;
        this.serviceSearchCache = Caffeine.newBuilder().expireAfterWrite(timeToLive).maximumSize(capacity).build();
        this.serviceItemCache = Caffeine.newBuilder().expireAfterWrite(timeToLive).maximumSize(capacity).build();
    }

    /**
     * Метод поиска запроса
     */
    public PageResponse<ServiceChangeRequestCommonDto> search(Map<String, Object> serviceChangeReqFilter, Pageable pageable) {
        HashMap<String, Object> filter = buildFilter(serviceChangeReqFilter);
        SearchServiceChangeReqCacheKey cacheKey = new SearchServiceChangeReqCacheKey(filter, pageable);
        PageResponse<ServiceChangeRequestCommonDto> cacheResult = serviceSearchCache.getIfPresent(cacheKey);
        if (Objects.nonNull(cacheResult)) {
            return cacheResult;
        }

        PageResponse<ServiceChangeRequestCommonDto> result = searchService.searchServiceChangeRequest(filter, pageable, ServiceChangeRequestCommonDto.class, 1, 0);
        sortResult(result.getContent(), pageable);
        serviceSearchCache.put(cacheKey, result);
        return result;
    }

    //TODO: нельзя кешировать получение объекта запроса. Потому что детализации изменяются чаще, чем обновляется кеш.
    // Допустимо кешировать только объект услуги.

    /**
     * Метод получения запроса по идентификатору
     */
    public ServiceDto getItem(UUID uuid) {
        ServiceChangeRequestDto serviceChangeReqDto = searchService.getServiceChangeRequestItem(uuid, ServiceChangeRequestDto.class, 2, 2);
        if (requiredUserOrgFilter() && !Objects.equals(serviceChangeReqDto.getServiceId().getOrgUuid(), getUserOrgId())) {
            throw new AccessDeniedException("Запрашиваемая запись не принадлежит организации");
        }
        filterChanges(serviceChangeReqDto.getServiceChanges());

        ServiceDto result = getServiceItem(serviceChangeReqDto.getServiceUuid());
        result.setServiceChangeRequest(serviceChangeReqDto);
        return result;
    }

    /**
     * Получаем объект услуги, связанный с запросом.
     * Кешируем объект услуги, так как затратно получать его из БД со всеми детализациями
     */
    private ServiceDto getServiceItem(UUID serviceUuid) {
        ServiceDto serviceFromCache = serviceItemCache.getIfPresent(serviceUuid);
        if (Objects.nonNull(serviceFromCache)) {
            return serviceFromCache;
        }
        ServiceDto result = searchService.getServiceItem(serviceUuid, ServiceDto.class, 1, 2);
        serviceItemCache.put(serviceUuid, result);
        return result;
    }

    /**
     * Метод создает запрос и логирует действия
     */
    public CatalogItemDTO create(UUID serviceUuid) {
        ServiceChangeRequestCommonDto item = createDto(serviceUuid);
        ServiceChangeRequestCommonDto res = mdmApiService.createCatalogItem(SERVICE_CHANGE_REQUEST, item, ServiceChangeRequestCommonDto.class);

        String author = getDisplayName();
        String actionText = "%s создал запрос №%s".formatted(author, item.getRequestNumber());
        ServiceActionLogDto serviceActionLogDto = new ServiceActionLogDto(author, actionText, serviceUuid);
        mdmApiService.createCatalogItem(CatalogNames.SERVICE_ACTION_LOG.getOrigin(), serviceActionLogDto, ServiceActionLogDto.class);

        return new CatalogItemDTO(res.getUuid());
    }

    private ServiceChangeRequestCommonDto createDto(UUID serviceUuid) {
        ServiceCommonDto serviceItem = searchService.getServiceItem(serviceUuid, ServiceCommonDto.class, 0, 0);
        ServiceRequestStatusDto statusDto = searchService.getServiceReqStatus(Map.of("code", "new"), null, 0, 0);
        PageResponse<ServiceChangeRequestCommonDto> response = searchService.searchServiceChangeRequest(
                Map.of("serviceId", serviceItem), Pageable.ofSize(1), ServiceChangeRequestCommonDto.class, 0, 0);

        ServiceChangeRequestCommonDto item = new ServiceChangeRequestCommonDto();
        item.setRequestNumber("%s-%s".formatted(serviceItem.getProductNumber(), response.getTotalElements() + 1));
        item.setOrgProviderId(new OrgDto(getUserOrgId()));
        item.setServiceId(new ServiceCommonDto(serviceUuid));
        item.setCurrentStatusId(new ServiceRequestStatusDto(statusDto.getUuid()));
        item.setCurrentStatusDate(LocalDate.now());
        item.setStartVersion(serviceItem.getVersion());
        return item;
    }

    //TODO: в serviceChanges не возвращает oldValue и newValue для объектов. Слишком много данных, которые фронт даже не будет использовать.

    /**
     * В serviceChanges оставляем только информацию о последнем изменении
     */
    private void filterChanges(List<ServiceChangesDto> serviceChanges) {
        serviceChanges.forEach(it -> {
            if (!it.getServiceLabelMappingId().isSimpleType()) {
                it.setOldValue(null);
                it.setNewValue(null);
            }
        });

//        Set<String> seenCodes = new HashSet<>();
//        serviceChanges.sort(Comparator.comparing(
//                ServiceChangesDto::getCreationDate,
//                Comparator.nullsLast(Comparator.reverseOrder())
//        ));
//        serviceChanges.removeIf(item -> !seenCodes.add(item.getServiceLabelMappingId().getCode()));
    }


    private HashMap<String, Object> buildFilter(Map<String, Object> serviceChangeReqFilter) {
        HashMap<String, Object> filter = CollectionUtils.isEmpty(serviceChangeReqFilter) ? new HashMap<>() : new HashMap<>(serviceChangeReqFilter);
        if (requiredUserOrgFilter()) {
            filter.put("serviceId.orgId", getUserOrgId());
        }
        return filter;
    }

    private void sortResult(List<ServiceChangeRequestCommonDto> serviceList, Pageable pageable) {
        if (CollectionUtils.isEmpty(serviceList) || pageable.getSort().isUnsorted()) {
            return;
        }

        Comparator<ServiceChangeRequestCommonDto> comparator = null;

        for (Sort.Order order : pageable.getSort()) {
            Comparator<ServiceChangeRequestCommonDto> currentComparator = getComparatorForProperty(order.getProperty());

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

    private Comparator<ServiceChangeRequestCommonDto> getComparatorForProperty(String property) {
        return switch (property) {
            case "requestNumber" ->
                    Comparator.comparing(ServiceChangeRequestCommonDto::getRequestNumber, Comparator.nullsLast(Comparator.naturalOrder()));
            case "productName" ->
                    Comparator.comparing((ServiceChangeRequestCommonDto it) -> it.getServiceId().getProductName(), Comparator.nullsLast(Comparator.naturalOrder()));
            case "productNumber" ->
                    Comparator.comparing((ServiceChangeRequestCommonDto it) -> it.getServiceId().getProductNumber(), Comparator.nullsLast(Comparator.naturalOrder()));
            case "currentStatusId" ->
                    Comparator.comparing((ServiceChangeRequestCommonDto it) -> it.getCurrentStatusId().getCaption(), Comparator.nullsLast(Comparator.naturalOrder()));
            case "orgId" ->
                    Comparator.comparing((ServiceChangeRequestCommonDto it) -> it.getServiceId().getOrgCaption(), Comparator.nullsLast(Comparator.naturalOrder()));
            case "recEmployeeId" ->
                    Comparator.comparing(ServiceChangeRequestCommonDto::getRecEmployeeFullName, Comparator.nullsLast(Comparator.naturalOrder()));
            case "createDate" ->
                    Comparator.comparing(ServiceChangeRequestCommonDto::getCreateDate, Comparator.nullsLast(Comparator.naturalOrder()));
            case "finishDate" ->
                    Comparator.comparing(ServiceChangeRequestCommonDto::getFinishDate, Comparator.nullsLast(Comparator.naturalOrder()));
            default -> null;
        };
    }

    /**
     * Фиксирует изменения, которые пользователь хочет внести в сущность услуги в рамках своего запроса и сохраняет в детализацию service_changes.
     *
     * @param uuid     запроса на изменение услуги
     * @param services новые и существующее описание услуги
     */
    // TODO: в бд уникальная связка service_change_request_id + service_label_mapping_id. В рамках одного запроса изменяем одно поле.
    public Map<String, List<Object>> saveChanges(UUID uuid, SaveChangesRequestDto services) {

        List<Object> saved = new ArrayList<>();
        List<Object> updated = new ArrayList<>();
        List<Object> deleted = new ArrayList<>();

        List<Object> requestBody = new ArrayList<>();

        Map<String, Map<String, String>> differences = getDifferences(uuid, services.getNewValue());
        Map<String, ServiceChangesDto> serviceChangeRequests = getServiceChangeRequests(uuid);
        Map<String, UUID> labelMappingMap = getLabelMappings(differences);

        for (Map.Entry<String, Map<String, String>> difference : differences.entrySet()) {
            String fieldOrigin = difference.getKey();
            //TODO: данное api только не сравнивает значения, если порядок в сложном объекте изменен. Изменили порядок записей - передаем на согласование.
            String oldValue = difference.getValue().get("oldValue");
            String newValue = difference.getValue().get("newValue");

            // уже есть запрос на изменение поля
            if (serviceChangeRequests.containsKey(fieldOrigin)) {
                ServiceChangesDto changeRequest = serviceChangeRequests.get(fieldOrigin);

                // Выставляем новое значение и дату только если полученное newValue отличается от существующего
                if (!Objects.equals(newValue, changeRequest.getNewValue())) {
                    changeRequest.setNewValue(newValue);
                    changeRequest.setCreationDate(OffsetDateTime.now());
                }
                updated.add(changeRequest);  // TODO: к удалению
                requestBody.add(changeRequest);
                serviceChangeRequests.remove(fieldOrigin);
            } else if (labelMappingMap.containsKey(fieldOrigin)) {
                // создаем запрос, только если в service_label_mapping определено данное поле
                saved.add(new ServiceChangesDto(oldValue, newValue, labelMappingMap.get(fieldOrigin))); //TODO: к удалению
                requestBody.add(new ServiceChangesDto(oldValue, newValue, labelMappingMap.get(fieldOrigin)));
            }
        }
        if (!requestBody.isEmpty()) {
            mdmApiService.updateCatalogItem(uuid, SERVICE_CHANGE_REQUEST, Map.of(CatalogNames.SERVICE_CHANGES.getOrigin(), requestBody), CatalogItemDTO.class);
        }
        // Если существующая запись в детализации service_changes не попала в differences, значит old_value и new_value совпали.
        // Значит пользователь вернул значение к исходному и такой запрос необходимо удалить
        for (ServiceChangesDto serviceChangesDto : serviceChangeRequests.values()) {
            mdmApiService.deleteDetailItem(uuid, serviceChangesDto.getUuid(), SERVICE_CHANGE_REQUEST, CatalogNames.SERVICE_CHANGES.getOrigin());
            deleted.add(serviceChangesDto.getServiceLabelMappingId().getCode()); //TODO: к удалению
        }

        return Map.of("updated", updated, "deleted", deleted, "saved", saved);
    }

    /**
     * Получение информации из справочника service_label_mapping
     *
     * @param differences изменения между двумя объектами услуг
     * @return {@code Map}, где key - origin поля, value - uuid записи в справочнике
     */
    private Map<String, UUID> getLabelMappings(Map<String, Map<String, String>> differences) {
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
    private Map<String, ServiceChangesDto> getServiceChangeRequests(UUID uuid) {
        List<ServiceChangesDto> changeRequestDto = searchService.getServiceChanges(uuid, Pageable.ofSize(100), 1, 0).getContent();
        return changeRequestDto.stream()
                .collect(Collectors.toMap(it -> it.getServiceLabelMappingId().getCode(), item -> item));
    }

    //TODO: old_value - NOT NULL поле. И new_value тоже должно принимать пустую строку, можно ведь запросить удаление значения.
    private String getStringValue(JsonNode value) {
        String res = value.isValueNode() ? value.asString() : value.toString();
        return StringUtils.hasText(res) ? res : "EMPTY";
    }

    // TODO: 1. можно передавать 2 объекта.
    //  2. Можно передавать 1 объект и искать другой объект по uuid запроса.
    //  3. Можно передавать 1 объект и брать uuid услуги из него же.
    //  Надежнее всего брать услугу по uuid запроса, чтобы избежать кейса с преднамеренной подменой uuid.
    //  Подумать откуда легче, быстрее и безопаснее брать UUID услуги

    /**
     * Сравнивает все поля двух объектов serviceDto, связанный с запросом на изменение услуги.
     *
     * @return - Map старых и новых значений, где ключ - origin поля
     */
    public Map<String, Map<String, String>> getDifferences(UUID serviceChangeReqUuid, ServiceDto newServiceValue) {

        //либо так
        ServiceChangeRequestCommonDto serviceChangeReqDto = searchService.getServiceChangeRequestItem(serviceChangeReqUuid, ServiceChangeRequestCommonDto.class, 0, 0);
        // либо services.getNewValue().getUuid()
        ServiceDto serviceOldValue = getServiceItem(serviceChangeReqDto.getServiceUuid());

        ObjectNode oldNode = objectMapper.valueToTree(serviceOldValue);
        ObjectNode newNode = objectMapper.valueToTree(newServiceValue);

        Map<String, Map<String, String>> differences = new HashMap<>();

        for (Map.Entry<String, JsonNode> entry : oldNode.properties()) {
            String fieldName = entry.getKey();
            JsonNode oldValue = entry.getValue();
            JsonNode newValue = newNode.get(fieldName);

            if (!Objects.equals(oldValue, newValue)) {
                Map<String, String> values = Map.of("oldValue", getStringValue(oldValue),
                        "newValue", getStringValue(newValue));
                differences.put(fieldName, values);
            }
        }
        return differences;
    }

    /**
     * Метод изменяет текущий статус запроса + пишет в детализацию history подробности данного изменения (comment + document)
     */
    public Map<String, Object> saveHistory(UUID uuid, HistoryRequestDto requestDto) {

        ServiceRequestStatusDto statusDto = searchService.getServiceReqStatus(Map.of("code", requestDto.getStatusCode()), null, 0, 0);

        // TODO: если оставлен комментарий с текущим статусом, нужно ли обновлять? Если нет, то как определить, что статус совпал?
        //  Фронт будет передавать переменную isCurrentStatus или же беку делать запрос в БД и проверять статус.
        CatalogItemDTO requestBody = new CatalogItemDTO(Map.of("currentStatusId", statusDto.getUuid(), "currentStatusDate", LocalDate.now()));
        ServiceChangeRequestCommonDto result = mdmApiService.updateCatalogItem(uuid, SERVICE_CHANGE_REQUEST, requestBody, ServiceChangeRequestCommonDto.class);

        HistoryDto dto = new HistoryDto(requestDto, statusDto.getUuid(), getUserId());
        CatalogItemDTO res = mdmApiService.createDetailItem(uuid, SERVICE_CHANGE_REQUEST, CatalogNames.HISTORY.getOrigin(), dto, CatalogItemDTO.class);

        Map<String, Object> map = new LinkedHashMap<>();
        map.put("createdHistory", res);
        map.put("updatedStatus", result.getCurrentStatusId());

        return map;
    }


}
