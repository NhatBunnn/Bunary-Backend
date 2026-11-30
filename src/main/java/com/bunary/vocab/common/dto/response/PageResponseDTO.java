package com.bunary.vocab.common.dto.response;

import org.springframework.data.domain.Page;

import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Builder
public class PageResponseDTO {

    private int currentPage;

    private int totalPages;

    private long totalItems;

    public PageResponseDTO(Page page) {
        this.currentPage = page.getNumber();
        this.totalPages = page.getTotalPages();
        this.totalItems = page.getTotalElements();
    }

    public PageResponseDTO(int currentPage, int totalPages, long totalItems) {
        this.currentPage = currentPage;
        this.totalPages = totalPages;
        this.totalItems = totalItems;
    }

}
