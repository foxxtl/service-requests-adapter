package ru.seventech.service.requests.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Getter;
import org.apache.commons.lang3.StringUtils;
import ru.seventech.service.requests.dto.annotation.NotFetch;
import ru.seventech.service.requests.dto.annotation.Uuidable;

import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Getter
@AllArgsConstructor
public class UserProfileDto implements Uuidable {

    private UUID uuid;

    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY, value = "firstName")
    private String firstName;

    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY, value = "lastName")
    private String lastName;

    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY, value = "patronymic")
    private String patronymic;

    /**
     * Кастомное поле для DTO ответа
     */
    private String fullName;

    @NotFetch
    public String getFullName() {
        return Stream.of(firstName, lastName, patronymic)
                .filter(StringUtils::isNotBlank)
                .collect(Collectors.joining(" "));
    }
}
