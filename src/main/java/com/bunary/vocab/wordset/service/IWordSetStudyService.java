package com.bunary.vocab.wordset.service;

import com.bunary.vocab.wordset.dto.response.WordSetStudyResDTO;

public interface IWordSetStudyService {
    WordSetStudyResDTO incrementStudyCount(Long wordSetId);
}
