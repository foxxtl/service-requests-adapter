package ru.seventech.service.requests.dto.service;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;
import ru.seventech.service.requests.dto.ServiceActionLogDto;
import ru.seventech.service.requests.dto.annotation.NotFetch;
import ru.seventech.service.requests.dto.service.detail.ClientDocs;
import ru.seventech.service.requests.dto.service.detail.ContactsOrgEkuDto;
import ru.seventech.service.requests.dto.service.detail.CostServiceDescEKU;
import ru.seventech.service.requests.dto.service.detail.EcmDocs;
import ru.seventech.service.requests.dto.service.detail.LegalReasonServEKU;
import ru.seventech.service.requests.dto.service.detail.RegionServEKU;
import ru.seventech.service.requests.dto.service.detail.WayApplicationEKU;
import ru.seventech.service.requests.dto.service.detail.WayResultEKU;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@Schema(description = "DTO справочника service")
@JsonIgnoreProperties(ignoreUnknown = true)
public class ServiceDto extends ServiceSearchDto {

    private String caption;
    private String interfaceUrl;
    private String otherInformEKU;
    private String infoVED;
    private String productInfo;
    private String recipient;
    private String codeBudget;
    private String subsideMax;
    private String subsideGoal;
    private String nameGRBS;
    private String description;
    private String result;
    private String shortNameGRBS;
    private String termServiceSite;
    private String subsideSum;
    private String subsideUID;
    private String idExtService;

    private Integer duration;

    @NotFetch
    @Schema(description = "Данные по связанной записи service_change_request")
    private ServiceChangeRequestDto serviceChangeRequest;

    public void setServiceChangeRequest(ServiceChangeRequestDto serviceChangeRequest) {
        serviceChangeRequest.setServiceId(null);
        this.serviceChangeRequest = serviceChangeRequest;
    }

    @NotFetch
    @Schema(description = "Данные по связанной записи service_actions_log")
    private List<ServiceActionLogDto> serviceActionsLog = new ArrayList<>();


    private Boolean myExportServiceEKU;
    private Boolean serviceActivityEKU;

    // ссылка
    private DirectionVedId directionVedId;

    // значения из списка
    private String mspEKU;
    private String subsideType;
    private List<String> branchExpImp;
    private String terrSementEKU;
    private String typeServicePayment;
    private String availabilityRegions;
    private List<String> clientCategoryEKU;
    private String subsideRecipientsSelection;

    // детализации
    private List<EcmDocs> ecmDocs;
    private List<ClientDocs> clientDocs;
    private List<WayResultEKU> wayResultEKU;
    private List<RegionServEKU> regionServEKU;
    private List<WayApplicationEKU> wayApplicationEKU;
    private List<LegalReasonServEKU> legalReasonServEKU;
    private List<CostServiceDescEKU> costServiceDescEKU;
    private List<ContactsOrgEkuDto> contactsOrgEKU = new ArrayList<>();

}
