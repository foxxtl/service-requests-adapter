package ru.seventech.service.requests.service;

import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.web.client.RestTemplate;
import ru.seventech.basetemplate.error.CustomMessageException;
import ru.seventech.basetemplate.util.BaseSecurityHelper;
import ru.seventech.service.requests.dto.NoticeRequestDto;
import ru.seventech.service.requests.dto.ProviderArmSettingsDto;
import ru.seventech.service.requests.dto.ServiceActionLogDto;
import ru.seventech.service.requests.dto.UserProfileDto;
import ru.seventech.service.requests.dto.enums.CatalogNames;
import ru.seventech.service.requests.dto.service.ServiceReqAddValuesDto;
import ru.seventech.service.requests.dto.service.ServiceSearchDto;
import ru.seventech.service.requests.service.mdm.MdmApiService;
import ru.seventech.service.requests.service.mdm.SearchService;
import ru.seventech.service.requests.service.notify.NotificationService;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.Collectors;

@Slf4j
@Service
public class NoticeRequestService extends BaseService {

    private final MdmApiService mdmApiService;
    private final SearchService searchService;
    private final NotificationService notificationService;
    private final PlaceholderRenderer placeholderRenderer;
    private final String ACTUALIZE_ACTION = "РЭЦ подтвердил актуальность услуги с текстом: %s, автор - %s, услуга: \"%s\"";
    private final String SEND_EMAIL_ACTION = "РЭЦ направил уведомление об актуализации с текстом: %s, автор - %s, услуга: \"%s\"";
    private final String NO_CONTACT_PERSON = "По услуге \"${productName}\" (Код продукта: ${productNumber}) не найдено контактное лицо Провайдера.";
    private final String ERROR_NOTICE = "По услуге \"${productName}\" (Код продукта: ${productNumber}) не удалось отправить уведомление контактному лицу Провайдера на email ${contactEmail}.";

    public NoticeRequestService(BaseSecurityHelper securityHelper, RestTemplate rest, MdmApiService mdmApiService,
                                SearchService searchService, NotificationService notificationService,
                                PlaceholderRenderer placeholderRenderer) {
        super(securityHelper, rest);
        this.mdmApiService = mdmApiService;
        this.searchService = searchService;
        this.notificationService = notificationService;
        this.placeholderRenderer = placeholderRenderer;
    }

    public void notice(NoticeRequestDto noticeRequestDto) {
        List<String> sendErrorsArray = new ArrayList<>();
        List<ServiceSearchDto> serviceList = getServiceByUuid( noticeRequestDto.getServiceUuids());
        List<UserProfileDto> userProfileList = searchUserProfileList(serviceList);

        // связываем список контактных лиц с организацией-провайдером
        Map<UUID, List<UserProfileDto>> profilesByOrgUuid = CollectionUtils.isEmpty(userProfileList)
                ? Collections.emptyMap()
                : userProfileList.stream().collect(Collectors.groupingBy(it -> it.getOrgId().getUuid()));

        for (ServiceSearchDto serviceDto : serviceList) {
            UUID orgUuid = Objects.nonNull(serviceDto.getOrgId()) ? serviceDto.getOrgId().getUuid() : null;

            List<UserProfileDto> profilesByService = Objects.nonNull(orgUuid)
                    ? profilesByOrgUuid.getOrDefault(orgUuid, Collections.emptyList())
                    : Collections.emptyList();

            if (!CollectionUtils.isEmpty(profilesByService)) {
                boolean atLeastOneNotificationSend = false;

                for (UserProfileDto profile : profilesByService) {
                    try {
                        String email = getTargetEmail(profile.getEmails()).orElseThrow(() -> new CustomMessageException("У профиля пользователя не указан email"));
                        notificationService.sendEmail(email, "armProviderNeedActualization", noticeRequestDto.getNoticeText(), Map.of());
                        atLeastOneNotificationSend = true;
                    } catch (Exception e) {
                        log.error("Error while sending email", e);
                        sendErrorsArray.add(placeholderRenderer.render(ERROR_NOTICE, getErrorNoticePlaceholders(serviceDto, getTargetEmail(profile.getEmails()).orElse("не указан"))));
                    }
                }
                if (atLeastOneNotificationSend) {
                    createOrUpdateServiceReqAddValues(serviceDto.getUuid(), item -> item.setNoticeSendDate(LocalDate.now()));
                    String actionText = SEND_EMAIL_ACTION.formatted(noticeRequestDto.getNoticeText(), getDisplayName(), serviceDto.getUuid());
                    createServiceLogAction(serviceDto.getUuid(), actionText);
                }
            } else {
                sendErrorsArray.add(placeholderRenderer.render(NO_CONTACT_PERSON, getServiceInfoPlaceholders(serviceDto)));
            }
        }
        if (CollectionUtils.isEmpty(sendErrorsArray)) {
            sendErrorsArray.add("Все уведомления отправлены без ошибок.");
        }
        notificationService.sendEmail(getContactCenterEmail(), "armProviderActualizationNoticeReport", null, Map.of("sendErrorsArray", sendErrorsArray));
    }

    private List<ServiceSearchDto> getServiceByUuid(List<UUID> serviceUuids) {
        return searchService.searchServices(Map.of("uuid_in", serviceUuids), null, ServiceSearchDto.class).getContent();
    }

    /**
     * Метод актуализации данных об услуге.
     */
    public void recActualize(NoticeRequestDto noticeRequestDto) {
        List<String> noticeArray = new ArrayList<>();
        List<ServiceSearchDto> serviceList = getServiceByUuid( noticeRequestDto.getServiceUuids());

        for (ServiceSearchDto serviceDto : serviceList) {
            String actionText = ACTUALIZE_ACTION.formatted(noticeRequestDto.getNoticeText(), getDisplayName(), serviceDto.getUuid());
            createServiceLogAction(serviceDto.getUuid(), actionText);

            createOrUpdateServiceReqAddValues(serviceDto.getUuid(), item -> {
                item.setServiceActualizeRecDate(noticeRequestDto.getActualizeDate());
                item.setServiceActualizeRecComment(noticeRequestDto.getNoticeText());
            });

            noticeArray.add("Услуга \"%s\" с идентификатором %s успешно актуализирована.".formatted(serviceDto.getProductName(), serviceDto.getUuid()));
        }
        // TODO: map.of содержит случайный ключ.
        notificationService.sendEmail(getContactCenterEmail(), "armRECActualizationNoticeReport", null, Map.of("sendErrorsArray", noticeArray));
    }

    /**
     * Метод ищет профили пользователей, связанные с услугами через их связь с организацией провайдером.
     */
    private List<UserProfileDto> searchUserProfileList(List<ServiceSearchDto> serviceList) {
        List<UUID> orgUuidList = serviceList.stream()
                .filter(serviceNoticeDto -> Objects.nonNull(serviceNoticeDto.getOrgId()))
                .map(it -> it.getOrgId().getUuid())
                .toList();

        if (CollectionUtils.isEmpty(orgUuidList)) {
            return Collections.emptyList();
        }

        Map<String, Object> filter = new HashMap<>();
        filter.put("blocked", false);
        filter.put("available", true);
        filter.put("emsRoles.emsOrgId_in", orgUuidList);
//        filter.put("emsRoles.emsRoleCode", "service_reg_provider");

        Map<String, Object> orCondition = new HashMap<>();
        orCondition.put("orgId_in", orgUuidList);
        orCondition.put("orgs.orgId_in", orgUuidList);

        Map<String, Object> andBlock = new HashMap<>();
        andBlock.put("or", List.of(orCondition));
        filter.put("and", andBlock);

        return searchService.searchUserProfile(filter, null, UserProfileDto.class).getContent();
    }

    /**
     * Выбираем email с типом main или любой другой.
     */
    public Optional<String> getTargetEmail(List<UserProfileDto.Email> emails) {
        if (!CollectionUtils.isEmpty(emails)) {
            return emails.stream()
                    .filter(it -> StringUtils.isNotBlank(it.getEmail()))
                    .max(Comparator.comparing(it -> "main".equals(it.getEmailType())))
                    .map(UserProfileDto.Email::getEmail);
        }
        return Optional.empty();
    }

    private void createServiceLogAction(UUID serviceUuid, String actionText) {
        ServiceActionLogDto serviceActionLogDto = new ServiceActionLogDto(getDisplayName(), actionText, serviceUuid);
        mdmApiService.createCatalogItem(CatalogNames.SERVICE_ACTION_LOG.getOrigin(), serviceActionLogDto, new ParameterizedTypeReference<>() {
        });
    }

    private void createOrUpdateServiceReqAddValues(UUID serviceUuid, Consumer<ServiceReqAddValuesDto> mapper) {
        List<ServiceReqAddValuesDto> serviceReqAdd = searchService.searchServiceReqAddValues(Map.of("serviceId", serviceUuid));

        if (CollectionUtils.isEmpty(serviceReqAdd)) {
            ServiceReqAddValuesDto newItem = new ServiceReqAddValuesDto(serviceUuid);
            mapper.accept(newItem);
            mdmApiService.createCatalogItem(CatalogNames.SERVICE_REQ_ADD_VALUES.getOrigin(), newItem, new ParameterizedTypeReference<>() {
            });
        } else {
            ServiceReqAddValuesDto existingItem = serviceReqAdd.get(0);
            mapper.accept(existingItem);
            mdmApiService.updateCatalogItem(CatalogNames.SERVICE_REQ_ADD_VALUES.getOrigin(), existingItem.getUuid(), existingItem, new ParameterizedTypeReference<>() {
            });
        }
    }

    private String getContactCenterEmail() {
        List<ProviderArmSettingsDto> providerArmSetting = searchService.searchProviderArmSettings(Map.of("code", "contact_center_email"));
        return providerArmSetting.get(0).getValue();
    }

    private Map<String, Object> getErrorNoticePlaceholders(ServiceSearchDto serviceDto, String email) {
        Map<String, Object> placeholders = getServiceInfoPlaceholders(serviceDto);
        placeholders.put("contactEmail", email);
        return placeholders;
    }

    private Map<String, Object> getServiceInfoPlaceholders(ServiceSearchDto serviceDto) {
        Map<String, Object> placeholders = new HashMap<>();
        placeholders.put("productName", serviceDto.getProductName());
        placeholders.put("productNumber", serviceDto.getProductNumber());
        return placeholders;
    }


}
