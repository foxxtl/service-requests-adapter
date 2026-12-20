package ru.seventech.service.requests.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.apache.commons.lang3.StringUtils;
import ru.seventech.service.requests.dto.annotation.NotFetch;
import ru.seventech.service.requests.dto.annotation.Uuidable;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Getter
@Setter
@JsonIgnoreProperties(ignoreUnknown = true)
@AllArgsConstructor
@Schema(description = "DTO справочника user_profile")
public class UserProfileDto implements Uuidable {

    private UUID uuid;

    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY, value = "orgId")
    private OrgDto orgId;

    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY, value = "firstName")
    private String firstName;

    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY, value = "lastName")
    private String lastName;

    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY, value = "middleName")
    private String middleName;

    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY, value = "emsRoles")
    private List<EmsRole> emsRoles;

    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY, value = "emails")
    private List<Email> emails;

    /**
     * Кастомное поле для DTO ответа
     */
    private String fullName;

    @NotFetch
    public String getFullName() {
        return Stream.of(firstName, lastName, middleName)
                .filter(StringUtils::isNotBlank)
                .collect(Collectors.joining(" "));
    }

    @Getter
    @Setter
    public static class EmsRole implements Uuidable {
        private UUID uuid;

        private String emsRoleCode;
        private String emsRoleName;
    }

    @Getter
    @Setter
    public static class Email implements Uuidable {
        private UUID uuid;

        private String emailType;
        private String email;
    }
}
