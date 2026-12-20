package ru.seventech.service.requests.service;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import ru.seventech.service.requests.dto.OrgDto;
import ru.seventech.service.requests.dto.service_change_request.ServiceChangeRequestCommonDto;
import ru.seventech.service.requests.dto.UserProfileDto;
import ru.seventech.service.requests.dto.api.PageResponse;
import ru.seventech.service.requests.dto.service.ServiceCommonDto;
import ru.seventech.service.requests.dto.service.fields.PortalEku;
import ru.seventech.service.requests.service.mdm.SearchService;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Slf4j
@Service
public class FilterService {

    private final SearchService searchService;

    private final int PAGE_SIZE = 10;

    private final Cache<Boolean, List<OrgDto>> serviceChangeReqOrgsCache;

    public FilterService(SearchService searchService,
                         @Value("${cache.search.time-to-live}") Duration timeToLive,
                         @Value("${cache.search.capacity}") int capacity) {
        this.searchService = searchService;
        this.serviceChangeReqOrgsCache = Caffeine.newBuilder().expireAfterWrite(timeToLive).maximumSize(capacity).build();
    }

    /**
     * Метод получает записи user_profile по набору фильтров
     *
     * @return - максимум 10 записей, удовлетворяющих условиям фильтрации
     */
    public List<UserProfileDto> findRecAdmin(String fullName) {
        Map<String, Object> filter = buildUserFilter(fullName);
        return searchService.searchUserProfile(filter, Pageable.ofSize(PAGE_SIZE), 0, 0).getContent();
    }

    /**
     * Метод объединяет две выборки и возвращает список уникальных организаций.
     * Выборка первая - список уникальных организаций, связанных с service
     * Выборка вторая - список уникальных организаций, связанных с service_change_request
     *
     * @return - максимум 10 организаций, удовлетворяющих условиям фильтрации
     */
    public List<OrgDto> findProviders(String orgCaption) {
        List<OrgDto> firstGroupOrgs = searchOrgInService(orgCaption);
        if (firstGroupOrgs.size() >= PAGE_SIZE) {
            return firstGroupOrgs.subList(0, PAGE_SIZE);
        }

        List<OrgDto> secondGroupOrgs = searchOrgInServiceChangeReq(orgCaption, firstGroupOrgs);
        return Stream.concat(firstGroupOrgs.stream(), secondGroupOrgs.stream()).limit(PAGE_SIZE).toList();
    }

    /**
     * Выполняет поиск организаций в справочнике service.
     *
     * @param orgCaption - опциональное поле для фильтрации организации по наименованию.
     * @return - список уникальных организаций
     */
    private List<OrgDto> searchOrgInService(String orgCaption) {
        HashMap<String, Object> filter = buildServiceFilter(orgCaption);
        PageResponse<ServiceCommonDto> response = searchService.searchServices(filter, Pageable.ofSize(50),
                ServiceCommonDto.class, 1, 0);

        return new ArrayList<>(
                response.getContent().stream()
                        .map(ServiceCommonDto::getOrgId)
                        .collect(Collectors.toMap(
                                OrgDto::getUuid,
                                Function.identity(),
                                (existing, replacement) -> existing,
                                HashMap::new
                        ))
                        .values()
        );
    }

    /**
     * Поиск организаций связанных с service_change_request через услугу.
     * Так как mdm не поддерживает фильтрацию через две ссылки, возникает необходимость вручную фильтровать все записи.
     * Поэтому метод сразу выгружает все организации в кеш и последующие запросы сразу работают с кешем.
     *
     * @param orgCaption опциональный фильтр организации по наименованию. Фильтрацию выполняем вручную.
     * @param orgList    список организаций, найденных через связь со справочником service, которые нужно исключить из выборки, чтобы избежать дублей.
     * @return - список уникальных организаций
     */
    private List<OrgDto> searchOrgInServiceChangeReq(String orgCaption, List<OrgDto> orgList) {
        List<OrgDto> uniqueOrgs = new ArrayList<>(Optional.ofNullable(serviceChangeReqOrgsCache.getIfPresent(true)).orElse(new ArrayList<>()));

        if (CollectionUtils.isEmpty(uniqueOrgs)) {
            uniqueOrgs = getAllOrgsFromServiceChangeReq();
            serviceChangeReqOrgsCache.put(true, uniqueOrgs);
        }

        if (!CollectionUtils.isEmpty(orgList)) {
            List<UUID> orgIds = orgList.stream().map(OrgDto::getUuid).toList();
            uniqueOrgs = uniqueOrgs.stream()
                    .filter(org -> orgIds.contains(org.getUuid()))
                    .toList();
        } else if (StringUtils.isNotBlank(orgCaption)) {
            String lowerCaseCaption = orgCaption.toLowerCase();
            uniqueOrgs = uniqueOrgs.stream()
                    .filter(org -> org.getDescription().toLowerCase().contains(lowerCaseCaption)
                            || (Objects.nonNull(org.getCaption()) && org.getCaption().toLowerCase().contains(lowerCaseCaption)))
                    .toList();
        }
        return uniqueOrgs;
    }

    /**
     * Выгружаем все организации, связанные с service_change_request и удовлетворяющие дефолтному фильтру
     */
    private List<OrgDto> getAllOrgsFromServiceChangeReq() {
        HashMap<String, Object> filter = buildServiceChangeReqFilter();
        PageResponse<ServiceChangeRequestCommonDto> searchRes = searchService.searchServiceChangeRequest(
                filter, Pageable.ofSize(250), ServiceChangeRequestCommonDto.class, 2, 0
        );

        List<ServiceChangeRequestCommonDto> response = new ArrayList<>(searchRes.getContent());

        for (int i = 1; i < searchRes.getTotalPages(); i++) {
            searchRes = searchService.searchServiceChangeRequest(
                    filter, PageRequest.of(i, 250), ServiceChangeRequestCommonDto.class, 2, 0
            );
            response.addAll(searchRes.getContent());
        }

        return new ArrayList<>(
                response.stream()
                        .map(it -> it.getServiceId().getOrgId())
                        .collect(Collectors.toMap(
                                OrgDto::getUuid,
                                Function.identity(),
                                (existing, replacement) -> existing,
                                HashMap::new
                        ))
                        .values()
        );
    }


    private HashMap<String, Object> buildServiceFilter(String caption) {
        HashMap<String, Object> filter = new HashMap<>();
        filter.put("publicPortalEKU_in", List.of(PortalEku.EDIT.getId(), PortalEku.READY.getId(), PortalEku.PUBLISH.getId()));

        if (StringUtils.isNotBlank(caption)) {
            HashMap<String, Object> orFilter = new HashMap<>();
            orFilter.put("orgId.caption_like_ci", caption);
            orFilter.put("orgId.description_like_ci", caption);
            filter.put("and", Map.of("or", orFilter));
        } else {
            filter.put("wo_orgId", null);
        }
        return filter;
    }

    /**
     * @return фильтр для поиска записей в service_change_request
     */
    private HashMap<String, Object> buildServiceChangeReqFilter() {
        HashMap<String, Object> filter = new HashMap<>();
        filter.put("serviceId.publicPortalEKU", PortalEku.REMOVE.getId());
        filter.put("serviceId.wo_orgId", null);
        return filter;
    }

    private HashMap<String, Object> buildUserFilter(String fullName) {
        HashMap<String, Object> filter = new HashMap<>();
        filter.put("blocked", false);
        filter.put("available", true);
        filter.put("emsRoles.emsRoleCode_in", List.of("service_reg_chief_admin", "service_reg_admin"));

        if (StringUtils.isNotBlank(fullName)) {
            HashMap<String, Object> orFilter = new HashMap<>();
            orFilter.put("firstName_like_ci", fullName);
            orFilter.put("lastName_like_ci", fullName);
            orFilter.put("middleName_like_ci", fullName);
            filter.put("and", Map.of("or", orFilter));
        }
        return filter;
    }
}
