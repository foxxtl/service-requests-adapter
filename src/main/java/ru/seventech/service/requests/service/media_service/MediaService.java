package ru.seventech.service.requests.service.media_service;

import com.google.common.util.concurrent.AbstractService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import ru.seventech.basetemplate.util.BaseSecurityHelper;

import ru.seventech.service.requests.dto.CatalogItemDTO;
import ru.seventech.service.requests.dto.enums.CatalogNames;
import ru.seventech.service.requests.dto.exception.MaxFileSizeExceededException;
import ru.seventech.service.requests.dto.exception.UnsupportedMimeTypeException;
import ru.seventech.service.requests.dto.media_service.AvailableMimeTypes;
import ru.seventech.service.requests.dto.media_service.UploadRequestDto;
import ru.seventech.service.requests.dto.service_change_request.ServiceChangeRequestDto;
import ru.seventech.service.requests.service.BaseService;
import ru.seventech.service.requests.service.MediaServiceAdapter;
import ru.seventech.service.requests.service.mdm.MdmApiService;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class MediaService extends BaseService {

    private final MediaServiceAdapter mediaServiceAdapter;
    private final MdmApiService mdmApiService;

    @Value("${files.restrictions.max-size}")
    private Long maxSize;


    public MediaService(RestTemplate rest, BaseSecurityHelper securityHelper, MediaServiceAdapter mediaServiceAdapter, MdmApiService mdmApiService) {
        super(securityHelper, rest);
        this.mediaServiceAdapter = mediaServiceAdapter;
        this.mdmApiService = mdmApiService;
    }


    public CatalogItemDTO getUploadLink(UploadRequestDto dto) {
        validateData(dto);
        dto.setAuthorId(getUserId());
        return mediaServiceAdapter.generateLink(dto);
    }

    public String geDownloadLink(UUID uuid) {
        return mediaServiceAdapter.geDownloadLink(uuid);
    }

    public String delete(UUID uuid) {
        return mediaServiceAdapter.delete(uuid);
    }

    private void validateData(UploadRequestDto dto) {
        if (maxSize < dto.getFileSize()){
            String error = "Превышен допустимый размер загружаемого файла в %s МБ. Приложите файл меньшего размера.".formatted(maxSize);
            throw new MaxFileSizeExceededException(error);
        }
        if (!AvailableMimeTypes.containsValue(dto.getContentType())) {
            String allTypes = AvailableMimeTypes.getAllTypes();
            String error = "Загружаемый видеофайл должен быть одного из указанных расширений: %s. Приложите файл допустимого расширения.".formatted(allTypes);
            throw new UnsupportedMimeTypeException(error);
        }
    }

    public UploadRequestDto getFileMetaInfo(UUID uuid) {
        return mediaServiceAdapter.getFileMetaInfo(uuid);
    }

    public void changeStatus(UUID uuid) {
        mediaServiceAdapter.changeStatus(uuid);
    }


}
