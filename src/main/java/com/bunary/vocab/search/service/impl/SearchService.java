package com.bunary.vocab.search.service.impl;


import com.bunary.vocab.search.service.ISearchService;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import com.bunary.vocab.search.dto.response.SearchResDTO;
import com.bunary.vocab.user.dto.response.UserResponseDTO;
import com.bunary.vocab.wordset.dto.response.WordSetReponseDTO;
import com.bunary.vocab.user.service.IUserService;
import com.bunary.vocab.wordset.service.IWordSetService;
import com.bunary.vocab.util.PageableUtil;

import lombok.AllArgsConstructor;

@AllArgsConstructor
@Service
public class SearchService implements ISearchService {
        private final IUserService userService;
        private final IWordSetService wordSetService;

        @Override
        public SearchResDTO search(String keyword, int size) {
                Pageable pageable = PageRequest.of(0, size, Sort.unsorted());

                Page<WordSetReponseDTO> wordsetPage = this.wordSetService.searchWordSets(keyword, pageable);
                Page<UserResponseDTO> userPage = this.userService.searchUsers(keyword, pageable);

                SearchResDTO searchResDTO = SearchResDTO.builder()
                                .wordSets(wordsetPage.getContent())
                                .totalWordSets(wordsetPage.getTotalElements())
                                .users(userPage.getContent())
                                .totalUsers(userPage.getTotalElements())
                                .build();

                return searchResDTO;
        }

}
