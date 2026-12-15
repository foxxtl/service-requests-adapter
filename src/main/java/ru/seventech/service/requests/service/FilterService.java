package ru.seventech.service.requests.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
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

    /**
     * Метод объединяет две выборки и возвращает список уникальных организаций.
     * Выборка первая - все записи справочника service в заданном статусе
     * Выборка вторая - все записи справочника service_change_request, ссылающиеся на услугу в заданном статусе
     */
    public PageResponse<OrgDto> findProviders() {
        Pageable pageable = Pageable.ofSize(1000);

        HashMap<String, Object> serviceFilter = new HashMap<>();
        serviceFilter.put("publicPortalEKU_in", List.of(PortalEku.EDIT.getId(), PortalEku.READY.getId(), PortalEku.PUBLISH.getId()));
        PageResponse<ServiceSearchDto> firstGroup = searchService.searchServices(serviceFilter, pageable, ServiceSearchDto.class, 1, 0);

        HashMap<String, Object> serviceChangeReqFilter = new HashMap<>();
        serviceChangeReqFilter.put("serviceId.publicPortalEKU", PortalEku.REMOVE.getId());
        PageResponse<ServiceChangeRequestSimpleDto> secondGroup = searchService.searchServiceChangeRequest(
                serviceChangeReqFilter, pageable, ServiceChangeRequestSimpleDto.class, 1, 0);

        List<OrgDto> firstGroupOrgs = firstGroup.getContent().stream()
                .map(ServiceSearchDto::getOrgId)
                .filter(Objects::nonNull)
                .toList();

        List<OrgDto> secondGroupOrgs = secondGroup.getContent().stream()
                .map(it -> it.getServiceId().getOrgId())
                .filter(Objects::nonNull)
                .toList();

        List<OrgDto> uniqueOrgs = Stream.concat(firstGroupOrgs.stream(), secondGroupOrgs.stream())
                .collect(Collectors.collectingAndThen(
                        Collectors.toMap(OrgDto::getUuid, Function.identity(), (existing, replacement) -> existing),
                        map -> new ArrayList<>(map.values())
                ));

        return new PageResponse<>(uniqueOrgs, firstGroup);
    }

    public PageResponse<UserProfileDto> findRecAdmin(String fullName, Pageable pageable) {
        Map<String, Object> filter = buildUserFilter(fullName);
        return searchService.searchUserProfile(filter, pageable, 0, 0);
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
