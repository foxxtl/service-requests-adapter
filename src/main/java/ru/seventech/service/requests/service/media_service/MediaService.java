package ru.seventech.service.requests.service.media_service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import ru.seventech.basetemplate.util.BaseSecurityHelper;
import ru.seventech.service.requests.dto.CatalogItemDTO;
import ru.seventech.service.requests.dto.exception.MaxFileSizeExceededException;
import ru.seventech.service.requests.dto.exception.UnsupportedMimeTypeException;
import ru.seventech.service.requests.dto.media_service.AvailableMimeTypes;
import ru.seventech.service.requests.dto.media_service.UploadRequestDto;
import ru.seventech.service.requests.service.BaseService;
import ru.seventech.service.requests.service.MediaServiceAdapter;

import java.util.UUID;

@Service
public class MediaService extends BaseService {

    private final MediaServiceAdapter mediaServiceAdapter;

    @Value("${files.restrictions.max-size}")
    private Long maxSize;


    public MediaService(RestTemplate rest, BaseSecurityHelper securityHelper, MediaServiceAdapter mediaServiceAdapter) {
        super(securityHelper, rest);
        this.mediaServiceAdapter = mediaServiceAdapter;
    }


    public CatalogItemDTO getUploadLink(UploadRequestDto dto) {
        validateData(dto);
        dto.setAuthorId(getUserId());
        return mediaServiceAdapter.generateLink(dto);
    }

    public String geDownloadLink(UUID uuid) {
        return mediaServiceAdapter.geDownloadLink(uuid);
    }

    public void delete(UUID uuid) {
        mediaServiceAdapter.delete(uuid);
    }

    private void validateData(UploadRequestDto dto) {
        if (maxSize < dto.getFileSize()) {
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
