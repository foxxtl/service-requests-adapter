package ru.seventech.service.requests.dto.media_service;

import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@Getter
@Setter
public class UploadRequestDto {


    private String fileName;
    private String contentType;
    private String hashSum;
    private Long fileSize;
    private UUID authorId;
}
