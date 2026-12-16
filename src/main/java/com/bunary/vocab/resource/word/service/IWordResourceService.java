package com.bunary.vocab.resource.word.service;

import java.util.List;

import com.bunary.vocab.resource.word.dto.response.WordMorphemeDetailResDTO;
import com.bunary.vocab.resource.word.dto.response.WordMorphemeRelationResDTO;
import com.bunary.vocab.resource.word.dto.response.WordResourceResDTO;

public interface IWordResourceService {
    List<WordResourceResDTO> search(String keyword);
    WordResourceResDTO getByWord(String word);
    List<WordMorphemeRelationResDTO> listMorphemes(String type);
    WordMorphemeDetailResDTO getMorphemeDetail(String token);
}
