package com.bunary.vocab.word.service;

import java.util.List;

import com.bunary.vocab.word.dto.response.WordResourceResDTO;

public interface IWordResourceService {
    List<WordResourceResDTO> search(String keyword);
    WordResourceResDTO getByWord(String word);
}
