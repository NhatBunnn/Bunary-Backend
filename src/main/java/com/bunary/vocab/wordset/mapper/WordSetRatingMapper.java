package com.bunary.vocab.wordset.mapper;


import com.bunary.vocab.common.mapper.IMapper;
import org.springframework.stereotype.Service;

import com.bunary.vocab.wordset.dto.response.WordSetRatingResDTO;
import com.bunary.vocab.wordset.dto.request.WordSetRatingReqDTO;
import com.bunary.vocab.wordset.model.WordSetRating;

import lombok.AllArgsConstructor;

@AllArgsConstructor
@Service
public class WordSetRatingMapper implements IMapper<WordSetRating, WordSetRatingReqDTO, WordSetRatingResDTO> {
    @Override
    public WordSetRating convertToEntity(WordSetRatingReqDTO dto) {
        WordSetRating rating = new WordSetRating();
        rating.setComment(dto.getComment());
        rating.setValue(dto.getValue());

        return rating;
    }

    @Override
    public WordSetRatingResDTO convertToResDTO(WordSetRating entity) {
        WordSetRatingResDTO ratingResDTO = new WordSetRatingResDTO();
        ratingResDTO.setId(entity.getId());
        ratingResDTO.setComment(entity.getComment());
        ratingResDTO.setValue(entity.getValue());
        ratingResDTO.setCreatedAt(entity.getCreatedAt());
        ratingResDTO.setUpdatedAt(entity.getUpdatedAt());

        return ratingResDTO;
    }
}
