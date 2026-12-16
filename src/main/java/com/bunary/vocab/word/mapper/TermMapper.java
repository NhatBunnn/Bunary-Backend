package com.bunary.vocab.word.mapper;


import com.bunary.vocab.common.mapper.IMapper;
import org.springframework.stereotype.Service;

import com.bunary.vocab.resource.word.dto.response.WordResourceResDTO;
import com.bunary.vocab.word.dto.request.TermReqDTO;
import com.bunary.vocab.resource.word.model.WordResource;

import lombok.AllArgsConstructor;

@AllArgsConstructor
@Service
public class TermMapper implements IMapper<WordResource, TermReqDTO, WordResourceResDTO> {
    @Override
    public WordResource convertToEntity(TermReqDTO dto) {
        throw new UnsupportedOperationException("Unimplemented method 'convertToEntity'");
    }

    @Override
    public WordResourceResDTO convertToResDTO(WordResource entity) {
        return WordResourceResDTO.builder()
                .id(entity.getId())
                .word(entity.getWord())
                .ipa(entity.getIpa())
                .audio(entity.getAudio())
                .partOfSpeech(entity.getPartOfSpeech())
                .definition(entity.getDefinition())
                .meaning(entity.getMeaning())
                .build();
    }
}
