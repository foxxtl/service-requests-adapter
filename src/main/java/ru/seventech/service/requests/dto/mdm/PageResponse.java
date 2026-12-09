package ru.seventech.service.requests.dto.mdm;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
public class PageResponse<T> implements Serializable {
    private List<T> content = new ArrayList<>();
    private long number;
    private long size;
    private long totalElements;
    private long totalPages;

    public PageResponse(List<T> content, PageResponse<?> pageResponse) {
        this.content = content;
        this.number = pageResponse.getNumber();
        this.size = content.size();
        this.totalElements = content.size();
    }
}
