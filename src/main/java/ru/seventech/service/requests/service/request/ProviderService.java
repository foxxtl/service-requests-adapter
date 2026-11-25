package ru.seventech.service.requests.service.request;

import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.web.client.RestTemplate;

import ru.seventech.basetemplate.util.BaseSecurityHelper;
import ru.seventech.service.requests.dto.ServiceChangeRequestSearchDto;
import ru.seventech.service.requests.dto.mdm.ItemParamsRequestDTO;
import ru.seventech.service.requests.dto.mdm.PageResponse;
import ru.seventech.service.requests.dto.service.ServiceChangeRequestDto;
import ru.seventech.service.requests.service.BaseService;
import ru.seventech.service.requests.service.mdm.SearchService;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

@Slf4j
@Service
public class ProviderService extends BaseService {

    private final SearchService searchService;

    public ProviderService(BaseSecurityHelper securityHelper, RestTemplate rest, SearchService searchService) {
        super(securityHelper, rest);
        this.searchService = searchService;
    }

    public PageResponse<ServiceChangeRequestSearchDto> search(Map<String, Object> serviceChangeReqFilter) {

        PageResponse<ServiceChangeRequestSearchDto> res = searchService.searchServiceChangeRequestSearch(getFilter(serviceChangeReqFilter));

        return res;
    }

    private HashMap<String, Object> getFilter(Map<String, Object> serviceChangeReqFilter) {
        HashMap<String, Object> filter = CollectionUtils.isEmpty(serviceChangeReqFilter) ? new HashMap<>() : new HashMap<>(serviceChangeReqFilter);
        if (requiredUserOrgFilter()) {
            filter.put("serviceId.orgId", getUserOrgId());
        }
        return filter;
    }

    public ServiceChangeRequestDto getItem(UUID uuid) {
        ServiceChangeRequestDto response = searchService.getProviderItem(uuid);
        if (requiredUserOrgFilter() && !Objects.equals(response.getOrgProviderId().getUuid(), getUserOrgId())) {
            throw new AccessDeniedException("Запрашиваемая запись не принадлежит организации");
        }
        return response;
    }








}
