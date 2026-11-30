package com.bunary.vocab.search.service;

import com.bunary.vocab.search.dto.response.SearchResDTO;

public interface ISearchService {
    SearchResDTO search(String keyword, int size);
}
