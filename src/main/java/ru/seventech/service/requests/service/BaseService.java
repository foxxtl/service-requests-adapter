package ru.seventech.service.requests.service;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.RequestEntity;
import org.springframework.http.ResponseEntity;
import org.springframework.util.CollectionUtils;
import org.springframework.web.client.RestTemplate;
import ru.seventech.basetemplate.dto.auth.UserInfo;
import ru.seventech.basetemplate.util.BaseSecurityHelper;
import ru.seventech.service.requests.dto.api.PageResponse;

import java.net.URI;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Function;

import static java.util.Objects.nonNull;

@Getter
public abstract class BaseService {

    private final RestTemplate rest;
    private final BaseSecurityHelper securityHelper;

    public BaseService(BaseSecurityHelper securityHelper, RestTemplate rest) {
        this.securityHelper = securityHelper;
        this.rest = rest;
    }

    protected HttpHeaders headers(boolean isPublic, MediaType mediaType) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(mediaType);
        prepareAuthenticationHeader(headers, isPublic);
        return headers;
    }

    protected HttpHeaders headers(boolean isPublic) {
        return headers(isPublic, MediaType.APPLICATION_JSON);
    }

    protected <T> RequestEntity<T> request(T object, HttpHeaders headers, HttpMethod method, URI uri) {
        return new RequestEntity<>(object, headers, method, uri);
    }

    protected RequestEntity request(HttpHeaders headers, HttpMethod method, URI uri) {
        return new RequestEntity(headers, method, uri);
    }

    protected String getToken() {
        return securityHelper.obtainSysAuthToken();
    }

    private void prepareAuthenticationHeader(HttpHeaders headers, boolean isPublic) {
        if (isPublic) {
            headers.set("Authorization", getToken());
        } else {
            String token = securityHelper.prepareAuthenticationHeader();

            if (nonNull(token)) {
                headers.set("Authorization", token);
            }
        }
    }

    public <T> T entityAction(Object requestBody, URI url, HttpMethod method, HttpHeaders headers, Class<T> responseType) {
        ResponseEntity<T> response = getRest().exchange(
                request(requestBody, headers, method, url),
                responseType
        );
        return response.getBody();
    }

    public <T> PageResponse<T> getPageItemsListAction(Object requestBody, URI url, HttpMethod method, HttpHeaders headers,
                                                      ParameterizedTypeReference<PageResponse<T>> typeReference) {
        ResponseEntity<PageResponse<T>> response = getRest().
                exchange(
                        request(requestBody, headers, method, url),
                        typeReference
                );

        return response.getBody();
    }

    private UserInfo getCurrentUserOnline() {
        return securityHelper.getCurrentUserOnline();
    }

    public UUID getUserOrgId() {
        UserInfo userInfo = getCurrentUserOnline();
        return UUID.fromString(userInfo.getOrganization().getId());
    }

    public String getDisplayName() {
        UserInfo userInfo = getCurrentUserOnline();
        return userInfo.getUser().getDisplayName();
    }

    public UUID getUserId() {
        UserInfo userInfo = getCurrentUserOnline();
        return UUID.fromString(userInfo.getUser().getId());
    }

    /**
     * Пользователь имеет доступ только к записям своей организации
     */
    public boolean isServiceProvider() {
        UserInfo userInfo = getCurrentUserOnline();
        return userInfo.hasAnyRole(List.of("service_req_provider"));
    }

    public boolean isRecEmployee() {
        UserInfo userInfo = getCurrentUserOnline();
        return userInfo.hasAnyRole(List.of("service_reg_admin", "service_reg_chief_admin"));
    }

    /**
     * Кастомный метод сортировки списка. Необходим, так как итоговый список формируется из нескольких независимых выборок.
     *
     * @param list               список объектов
     * @param sort               параметры сортировки
     * @param comparatorProvider условия сравнения полей
     */
    public <T> void sortResult(List<T> list, Sort sort, Function<String, Comparator<T>> comparatorProvider) {

        if (CollectionUtils.isEmpty(list) || sort.isUnsorted()) {
            return;
        }

        sort.stream()
                .map(order -> {
                    Comparator<T> comp = comparatorProvider.apply(order.getProperty());
                    return (comp != null && order.isDescending()) ? comp.reversed() : comp;
                })
                .filter(Objects::nonNull)
                .reduce(Comparator::thenComparing)
                .ifPresent(list::sort);
    }

}

