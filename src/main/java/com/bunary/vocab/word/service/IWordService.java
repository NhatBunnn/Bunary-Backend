package com.bunary.vocab.word.service;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.bunary.vocab.word.dto.response.WordReponseDTO;
import com.bunary.vocab.word.model.Word;

public interface IWordService {
    List<Word> saveAll(List<Word> word);

    public Page<WordReponseDTO> findByWordSetId(Long wordSet, Pageable pageable);

}
