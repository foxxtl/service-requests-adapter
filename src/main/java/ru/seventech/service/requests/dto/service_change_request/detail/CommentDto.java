package ru.seventech.service.requests.dto.service_change_request.detail;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import ru.seventech.service.requests.dto.CatalogItemDTO;
import ru.seventech.service.requests.dto.annotation.FetchFieldName;
import ru.seventech.service.requests.dto.annotation.Uuidable;
import ru.seventech.service.requests.dto.api.CommentRequestDto;

import java.time.OffsetDateTime;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class CommentDto implements Uuidable {

    private UUID uuid;

    private UUID document;

    private String comment;

    @NotNull
    private CatalogItemDTO userId;

    @NotNull
//    @FetchFieldName(name = "isFromRec")
    private Boolean isFromRec;

    @NotNull
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss.SSSZ")
    private OffsetDateTime commentDate;

    public CommentDto(CommentRequestDto requestDto, UUID userId, boolean isFromRec) {
        this.isFromRec = isFromRec;
        this.comment = requestDto.getComment();
        this.commentDate = OffsetDateTime.now();
        this.document = requestDto.getDocument();
        this.userId = new CatalogItemDTO(userId);
    }

    public void update(CommentRequestDto requestDto) {
        this.comment = requestDto.getComment();
        this.commentDate = OffsetDateTime.now();
        this.document = requestDto.getDocument();
    }

}


