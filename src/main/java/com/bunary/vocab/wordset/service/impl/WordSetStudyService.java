package com.bunary.vocab.wordset.service.impl;


import com.bunary.vocab.wordset.service.IWordSetStudyService;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.bunary.vocab.code.ErrorCode;
import com.bunary.vocab.wordset.dto.response.WordSetStudyResDTO;
import com.bunary.vocab.exception.ApiException;
import com.bunary.vocab.wordset.mapper.WordSetStudyMapper;
import com.bunary.vocab.user.model.User;
import com.bunary.vocab.wordset.model.WordSet;
import com.bunary.vocab.wordset.model.WordSetStudy;
import com.bunary.vocab.wordset.repository.WordSetRepository;
import com.bunary.vocab.wordset.repository.WordSetStudyRepo;
import com.bunary.vocab.security.SecurityUtil;

import jakarta.transaction.Transactional;
import lombok.AllArgsConstructor;

@AllArgsConstructor
@Service("wordSetStudyService")
public class WordSetStudyService implements IWordSetStudyService {
    private final WordSetStudyRepo wordSetStudyRepo;
    private final WordSetStudyMapper wordSetStudyMapper;
    private final SecurityUtil securityUtil;
    private final WordSetRepository wordSetRepository;

    @Transactional
    @Override
    public WordSetStudyResDTO incrementStudyCount(Long wordSetId) {
        if (!this.wordSetRepository.existsById(wordSetId)) {
            throw new ApiException(ErrorCode.ID_NOT_FOUND);
        }

        UUID currentUserId = UUID.fromString(securityUtil.getCurrentUser().get());

        WordSetStudy wordSetStudy = this.wordSetStudyRepo.findByWordSetIdAndUserId(wordSetId,
                currentUserId);

        if (wordSetStudy == null) {
            wordSetStudy = new WordSetStudy();
            wordSetStudy.setStudyCount(1);
            wordSetStudy.setUser(User.builder().id(currentUserId).build());
            wordSetStudy.setWordSet(WordSet.builder().id(wordSetId).build());
        } else {
            wordSetStudy.setStudyCount(wordSetStudy.getStudyCount() + 1);
        }

        return this.wordSetStudyMapper.convertToResDTO(
                this.wordSetStudyRepo.save(wordSetStudy));
    }
}
