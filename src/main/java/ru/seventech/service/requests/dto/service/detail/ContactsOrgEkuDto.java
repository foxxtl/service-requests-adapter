package ru.seventech.service.requests.dto.service.detail;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;
import ru.seventech.service.requests.dto.OrgDto;
import ru.seventech.service.requests.dto.annotation.Uuidable;

import java.time.LocalDate;
import java.util.UUID;

@Getter
@Setter
@Schema(description = "Детализация справочника service")
public class ContactsOrgEkuDto implements Uuidable {

    private UUID uuid;
    private String email;
    private int orderContactsOrgEKU;
    private String fullName;
    private String position;
    private String phone;
    private String address;
    private String site;
    private String contactsAcceptComment;

    private OrgDto organization;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
    private LocalDate contactsAcceptFrom;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
    private LocalDate contactsAcceptTo;
}
