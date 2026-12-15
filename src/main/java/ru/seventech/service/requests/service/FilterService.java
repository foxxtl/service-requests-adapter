package ru.seventech.service.requests.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import ru.seventech.service.requests.dto.OrgDto;
import ru.seventech.service.requests.dto.ServiceChangeRequestSimpleDto;
import ru.seventech.service.requests.dto.UserProfileDto;
import ru.seventech.service.requests.dto.mdm.PageResponse;
import ru.seventech.service.requests.dto.service.ServiceSearchDto;
import ru.seventech.service.requests.dto.service.fields.PortalEku;
import ru.seventech.service.requests.service.mdm.SearchService;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Slf4j
@Service
@RequiredArgsConstructor
public class FilterService {

    private final SearchService searchService;

    private final int PAGE_SIZE = 10;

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
     * Выборка первая - список уникальных организаций, связанных с service_change_request
     * Выборка вторая - список уникальных организаций, связанных с service
     *
     * @return - максимум 10 организаций, удовлетворяющих условиям фильтрации
     */
    public List<OrgDto> findProviders(String orgCaption) {
        List<OrgDto> firstGroupOrgs = searchOrgInServiceChangeReq(orgCaption);

        if (firstGroupOrgs.size() >= PAGE_SIZE) {
            return firstGroupOrgs.subList(0, PAGE_SIZE);
        }

        List<OrgDto> secondGroupOrgs = searchOrgInService(orgCaption, firstGroupOrgs);
        return Stream.concat(secondGroupOrgs.stream(), firstGroupOrgs.stream()).limit(PAGE_SIZE).toList();
    }

    /**
     * Поиск организаций связанных с service_change_request через услугу.
     *
     * @param orgCaption опциональное поле для фильтрации организации по наименованию.
     *                Так как mdm не поддерживает фильтрацию через две ссылки, то если caption не пустой, отбираем все записи справочника,
     *                удовлетворяющие минимальному условию, и проводим фильтрацию вручную.
     * @return - список уникальных организаций
     */
    private List<OrgDto> searchOrgInServiceChangeReq(String orgCaption) {
        HashMap<String, Object> serviceChangeReqFilter = buildServiceChangeReqFilter();
        Pageable pageable = StringUtils.isNotBlank(orgCaption) ? Pageable.ofSize(1000) : PageRequest.ofSize(25);

        PageResponse<ServiceChangeRequestSimpleDto> response = searchService.searchServiceChangeRequest(
                serviceChangeReqFilter, pageable, ServiceChangeRequestSimpleDto.class, 2, 0
        );

        List<OrgDto> uniqueOrgs = new ArrayList<>(
                response.getContent().stream()
                        .map(it -> it.getServiceId().getOrgId())
                        .collect(Collectors.toMap(
                                OrgDto::getUuid,
                                Function.identity(),
                                (existing, replacement) -> existing,
                                HashMap::new
                        ))
                        .values()
        );

        if (!CollectionUtils.isEmpty(uniqueOrgs) && StringUtils.isNotBlank(orgCaption)) {
            String lowerCaseCaption = orgCaption.toLowerCase();
            uniqueOrgs = uniqueOrgs.stream()
                    .filter(org -> org.getDescription().toLowerCase().contains(lowerCaseCaption)
                            || (Objects.nonNull(org.getCaption()) && org.getCaption().toLowerCase().contains(lowerCaseCaption)))
                    .toList();
        }

        return uniqueOrgs;
    }

    /**
     * Выполняет поиск организаций в справочнике service.
     * Из выборки исключаем записи, ссылающиеся на ранее подобранные организации.
     *
     * @param orgCaption - опциональное поле для фильтрации организации по наименованию.
     * @param orgList - список организаций, найденных через связь со справочником service_change_request.
     * @return - список уникальных организаций
     */
    private List<OrgDto> searchOrgInService(String orgCaption, List<OrgDto> orgList) {
        HashMap<String, Object> serviceFilter = buildServiceFilter(orgCaption, orgList);
        PageResponse<ServiceSearchDto> response = searchService.searchServices(serviceFilter, Pageable.ofSize(25),
                ServiceSearchDto.class, 1, 0);

        return new ArrayList<>(
                response.getContent().stream()
                        .map(ServiceSearchDto::getOrgId)
                        .collect(Collectors.toMap(
                                OrgDto::getUuid,
                                Function.identity(),
                                (existing, replacement) -> existing,
                                HashMap::new
                        ))
                        .values()
        );
    }


    private HashMap<String, Object> buildServiceFilter(String caption, List<OrgDto> orgList) {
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
        if (!CollectionUtils.isEmpty(orgList)) {
            filter.put("wo_orgId_in", orgList.stream().map(OrgDto::getUuid).toList());
        }
        return filter;
    }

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
