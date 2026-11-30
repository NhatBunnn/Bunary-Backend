package com.bunary.vocab.wordset.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.bunary.vocab.wordset.dto.response.WordSetRatingResDTO;
import com.bunary.vocab.wordset.dto.request.WordSetRatingReqDTO;

public interface IWordSetRatingService {
    WordSetRatingResDTO createOrUpdateRating(WordSetRatingReqDTO ratingReqDTO, long wordSetId);

    void delete(Long ratingId);

    Page<WordSetRatingResDTO> findAllByWordSetId(long wordSetId, Pageable pageable);

}
