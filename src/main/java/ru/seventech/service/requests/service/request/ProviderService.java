package ru.seventech.service.requests.service.request;

import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import ru.seventech.basetemplate.util.BaseSecurityHelper;
import ru.seventech.service.requests.dto.mdm.ItemParamsRequestDTO;
import ru.seventech.service.requests.dto.service.ServiceChangeRequestDto;
import ru.seventech.service.requests.service.BaseService;
import ru.seventech.service.requests.service.mdm.SearchService;

import java.util.List;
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

    public List<ServiceChangeRequestDto> search(ItemParamsRequestDTO requestDto) {


        if (requiredUserOrgFilter()) {
            requestDto.getFilter().put("orgProviderId", getUserOrgId());
        }
        return searchService.searchServiceChangeRequest(requestDto.getFilter());
    }

    public ServiceChangeRequestDto getItem(UUID uuid) {
        ServiceChangeRequestDto response = searchService.getProviderItem(uuid);
        if (requiredUserOrgFilter() && !Objects.equals(response.getOrgProviderId().getUuid(), getUserOrgId())) {
            throw new AccessDeniedException("Запрашиваемая запись не принадлежит организации");
        }
        return response;
    }








}
