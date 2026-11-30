package com.bunary.vocab.wordset.mapper;


import com.bunary.vocab.common.mapper.IMapper;
import org.springframework.stereotype.Service;

import com.bunary.vocab.wordset.dto.response.WordSetStatResDTO;
import com.bunary.vocab.wordset.dto.request.WordSetStatReqDTO;
import com.bunary.vocab.wordset.model.WordSetStat;

import lombok.AllArgsConstructor;

@AllArgsConstructor
@Service
public class WordSetStatMapper implements IMapper<WordSetStat, WordSetStatReqDTO, WordSetStatResDTO> {
    @Override
    public WordSetStat convertToEntity(WordSetStatReqDTO dto) {

        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'convertToEntity'");
    }

    @Override
    public WordSetStatResDTO convertToResDTO(WordSetStat entity) {
        WordSetStatResDTO wsDTO = WordSetStatResDTO.builder()
                .viewCount(entity.getViewCount())
                .studyCount(entity.getStudyCount())
                .ratingAvg(entity.getRatingAvg())
                .ratingCount(entity.getRatingCount())
                .popularityScore(entity.getPopularityScore())
                .build();

        return wsDTO;
    }

}
