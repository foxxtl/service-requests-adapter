package ru.seventech.service.requests.dto.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum CatalogNames {

    SERVICE("service"),
    USER_PROFILE("user_profile"),
    PROVIDER_ARM_SETTINGS("provider_arm_settings"),
    NOTICE_TEMPLATE("notice_template"),
    SERVICE_CHANGE_REQUEST("service_change_request"),
    SERVICE_CHANGES("serviceChanges"),
    HISTORY("history"),
    COMMENTS("comments"),
    SERVICE_ACTION_LOG("service_actions_log"),
    QUESTIONNAIRE("questionnaire"),
    SERVICE_LABEL_MAPPING("service_label_mapping"),
    SERVICE_REQUEST_STATUSES("service_request_statuses"),
    SERVICE_REQ_ADD_VALUES("service_req_add_values");

    private final String origin;
}
