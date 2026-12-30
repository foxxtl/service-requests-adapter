package ru.seventech.service.requests.service.mdm;

import com.google.common.collect.ImmutableMap;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.core.ResolvableType;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;
import ru.seventech.basetemplate.util.BaseSecurityHelper;
import ru.seventech.service.requests.dto.api.ItemParamsRequestDTO;
import ru.seventech.service.requests.dto.api.PageResponse;
import ru.seventech.service.requests.service.BaseService;
import ru.seventech.service.requests.service.utils.MdmEntityToFetchFilterConverterServiceImpl;

import java.net.URI;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

@Service
@Slf4j
public class MdmApiService extends BaseService {

    private final MdmEntityToFetchFilterConverterServiceImpl fetchFilterConverter;

    @Value("${mdm-adapter.base-url}")
    private String mdmAdapterServiceUrl;

    @Value("${mdm-adapter.catalog-items-search-url-v2}")
    private String searchPath;

    @Value("${mdm-adapter.catalog-item-url-v2}")
    private String itemPath;

    @Value("${mdm-adapter.catalog-item-version-url-v2}")
    private String itemVersionPath;

    @Value("${mdm-adapter.catalog-item}")
    private String catalogItemPathV1;

    @Value("${mdm-adapter.catalog-item-create}")
    private String createPath;

    @Value("${mdm-adapter.catalog-item-detail-create}")
    private String createDetailPath;

    @Value("${mdm-adapter.catalog-item-detail-update}")
    private String updateDetailPath;

    @Value("${mdm-adapter.catalog-item-get-detail-items}")
    private String getDetailItemsPath;

    public MdmApiService(BaseSecurityHelper securityHelper, RestTemplate rest,
                         MdmEntityToFetchFilterConverterServiceImpl fetchFilterConverter) {
        super(securityHelper, rest);
        this.fetchFilterConverter = fetchFilterConverter;
    }

    public <T> PageResponse<T> searchCatalogItems(String catalogIdentifier, Map<String, Object> filter, Pageable pageable,
                                                  Class<T> clazz, int deepRefs, int deepDetails) {
        URI expand = getRest().getUriTemplateHandler().expand(mdmAdapterServiceUrl + searchPath,
                ImmutableMap.of("catalogIdentifier", catalogIdentifier));

        if (Objects.nonNull(pageable)) {
            expand = setPageSizeParams(expand, pageable);
        }

        List<Object> fetchFields = fetchFilterConverter.convert(clazz, deepRefs, deepDetails);
        ItemParamsRequestDTO paramsRequestDto = new ItemParamsRequestDTO(filter, fetchFields);

        ResolvableType resolvableType = ResolvableType.forClassWithGenerics(PageResponse.class, clazz);

        return getPageItemsListAction(paramsRequestDto, expand, HttpMethod.POST, headers(true), ParameterizedTypeReference.forType(resolvableType.getType()));
    }


    public <T> T getCatalogItem(String catalogIdentifier, UUID uuid, Class<T> clazz, int deepRefs, int deepDetails) {
        URI expand = getRest().getUriTemplateHandler().expand(mdmAdapterServiceUrl + itemPath,
                ImmutableMap.of("catalogIdentifier", catalogIdentifier, "uuid", uuid)
        );
        List<Object> fetchFields = fetchFilterConverter.convert(clazz, deepRefs, deepDetails);
        Map<String, Object> requestBody = Map.of("fetchFields", fetchFields);
        return entityAction(requestBody, expand, HttpMethod.POST, headers(true), clazz);
    }

    public <T> T getCatalogItemByVersion(String catalogIdentifier, UUID uuid, int versionId, Class<T> clazz, int deepRefs, int deepDetails) {
        URI expand = getRest().getUriTemplateHandler().expand(mdmAdapterServiceUrl + itemVersionPath,
                ImmutableMap.of("catalogIdentifier", catalogIdentifier, "uuid", uuid, "versionId", versionId)
        );
        List<Object> fetchFields = fetchFilterConverter.convert(clazz, deepRefs, deepDetails);
        Map<String, Object> requestBody = Map.of("fetchFields", fetchFields);
        return entityAction(requestBody, expand, HttpMethod.POST, headers(true), clazz);
    }

    public <T> T updateCatalogItem(UUID uuid, String catalogIdentifier, Object updateDto, Class<T> clazz) {
        URI expand = getRest().getUriTemplateHandler().expand(mdmAdapterServiceUrl + catalogItemPathV1,
                ImmutableMap.of("catalogIdentifier", catalogIdentifier, "uuid", uuid));

        Map<String, Object> requestBody = Map.of("fields", updateDto);

        return entityAction(requestBody, expand, HttpMethod.PUT, headers(true), clazz);
    }

    public <T> T createCatalogItem(String catalogIdentifier, Object createDto, Class<T> clazz) {
        URI expand = getRest().getUriTemplateHandler().expand(mdmAdapterServiceUrl + createPath,
                ImmutableMap.of("catalogIdentifier", catalogIdentifier));

        Map<String, Object> requestBody = Map.of("fields", createDto);

        return entityAction(requestBody, expand, HttpMethod.POST, headers(true), clazz);
    }

    public <T> PageResponse<T> getAllDetailItems(UUID uuid, String catalogIdentifier, String detailIdentifier, Pageable pageable,
                                                 Class<T> clazz, int deepRefs, int deepDetails) {
        URI expand = getRest().getUriTemplateHandler().expand(mdmAdapterServiceUrl + getDetailItemsPath,
                ImmutableMap.of("catalogIdentifier", catalogIdentifier,
                        "detailIdentifier", detailIdentifier,
                        "parentUuid", uuid));

        if (Objects.nonNull(pageable)) {
            expand = setPageSizeParams(expand, pageable);
        }

        List<Object> fetchFields = fetchFilterConverter.convert(clazz, deepRefs, deepDetails);
        ItemParamsRequestDTO paramsRequestDto = new ItemParamsRequestDTO(fetchFields);

        ResolvableType resolvableType = ResolvableType.forClassWithGenerics(PageResponse.class, clazz);

        return getPageItemsListAction(paramsRequestDto, expand, HttpMethod.POST, headers(true), ParameterizedTypeReference.forType(resolvableType.getType()));

    }

    public <T> T createDetailItem(UUID uuid, String catalogIdentifier, String detailIdentifier, Object createDto, Class<T> clazz) {
        URI expand = getRest().getUriTemplateHandler().expand(mdmAdapterServiceUrl + createDetailPath,
                ImmutableMap.of("catalogIdentifier", catalogIdentifier,
                        "detailIdentifier", detailIdentifier,
                        "parentUuid", uuid));

        Map<String, Object> requestBody = Map.of("fields", createDto);

        return entityAction(requestBody, expand, HttpMethod.POST, headers(true), clazz);
    }

    public <T> T updateDetailItem(UUID parentUuid, UUID uuid, String catalogIdentifier, String detailIdentifier, Object createDto, Class<T> clazz) {
        URI expand = getRest().getUriTemplateHandler().expand(mdmAdapterServiceUrl + updateDetailPath,
                ImmutableMap.of("catalogIdentifier", catalogIdentifier,
                        "detailIdentifier", detailIdentifier,
                        "parentUuid", parentUuid,
                        "uuid", uuid));

        Map<String, Object> requestBody = Map.of("fields", createDto);

        return entityAction(requestBody, expand, HttpMethod.PUT, headers(true), clazz);
    }

    public void deleteCatalogItem(UUID uuid, String catalogIdentifier) {
        URI expand = getRest().getUriTemplateHandler().expand(mdmAdapterServiceUrl + catalogItemPathV1,
                ImmutableMap.of("catalogIdentifier", catalogIdentifier, "uuid", uuid));

        entityAction(Map.of(), expand, HttpMethod.DELETE, headers(true), ResponseEntity.class);
    }

    public void deleteDetailItem(UUID parentUuid, UUID uuid, String catalogIdentifier, String detailIdentifier) {
        URI expand = getRest().getUriTemplateHandler().expand(mdmAdapterServiceUrl + updateDetailPath,
                ImmutableMap.of("catalogIdentifier", catalogIdentifier,
                        "detailIdentifier", detailIdentifier,
                        "parentUuid", parentUuid,
                        "uuid", uuid));

        entityAction(Map.of(), expand, HttpMethod.DELETE, headers(true), ResponseEntity.class);
    }

    private URI setPageSizeParams(URI expand, Pageable pageable) {
        UriComponentsBuilder uriBuilder = UriComponentsBuilder.fromUri(expand)
                .queryParam("page", pageable.getPageNumber())
                .queryParam("size", pageable.getPageSize());

        return uriBuilder.build(true).toUri();
    }

    private URI setSortParams(URI expand, Pageable pageable) {
        UriComponentsBuilder uriBuilder = UriComponentsBuilder.fromUri(expand);

        pageable.getSort().forEach(order -> {
            String res = order.getProperty() + "," + order.getDirection().name().toLowerCase();
            uriBuilder.queryParam("sort", res);
        });
        return uriBuilder.build(true).toUri();
    }

}
