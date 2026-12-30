package ru.seventech.service.requests.service;

import com.google.common.collect.ImmutableMap;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import ru.seventech.basetemplate.util.BaseSecurityHelper;
import ru.seventech.service.requests.dto.CatalogItemDTO;
import ru.seventech.service.requests.dto.media_service.UploadRequestDto;

import java.net.URI;
import java.util.Map;
import java.util.UUID;

@Service
public class MediaServiceAdapter extends BaseService {


    @Value("${mediafile-service.base-url}")
    private String baseUrl;

    @Value("${mediafile-service.link-generate}")
    private String linkGenerate;

    @Value("${mediafile-service.download}")
    private String download;

    @Value("${mediafile-service.meta}")
    private String meta;

    @Value("${mediafile-service.change-status}")
    private String changeStatus;

    @Value("${mediafile-service.delete}")
    private String delete;

    public MediaServiceAdapter(BaseSecurityHelper securityHelper, RestTemplate rest) {
        super(securityHelper, rest);
    }

    public CatalogItemDTO generateLink(Object requestBody) {
        URI expand = getRest().getUriTemplateHandler().expand(baseUrl + linkGenerate);
        return entityAction(requestBody, expand, HttpMethod.POST, headers(false), CatalogItemDTO.class);
    }


    public UploadRequestDto getFileMetaInfo(UUID uuid) {
        URI expand = getRest().getUriTemplateHandler().expand(baseUrl + meta, ImmutableMap.of("uuid", uuid));
        return entityAction(Map.of(), expand, HttpMethod.GET, headers(false), UploadRequestDto.class);
    }

    public void changeStatus(UUID uuid) {
        URI expand = getRest().getUriTemplateHandler().expand(baseUrl + changeStatus, ImmutableMap.of("uuid", uuid));
        entityAction(Map.of(), expand, HttpMethod.PATCH, headers(false), ResponseEntity.class);
    }

    public String geDownloadLink(UUID uuid) {
        URI expand = getRest().getUriTemplateHandler().expand(baseUrl + download, ImmutableMap.of("uuid", uuid));
        return entityAction(Map.of(), expand, HttpMethod.GET, headers(false), String.class);
    }

    public String delete(UUID uuid) {
        URI expand = getRest().getUriTemplateHandler().expand(baseUrl + delete, ImmutableMap.of("uuid", uuid));
        return entityAction(Map.of(), expand, HttpMethod.DELETE, headers(false), String.class);
    }
}
