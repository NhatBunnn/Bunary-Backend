package com.bunary.vocab.collection.dto.response;


import com.bunary.vocab.wordset.dto.response.WordSetReponseDTO;
import org.springframework.data.domain.Page;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CollectionWithWordSetsResDTO {
    private CollectionResDTO collection;
    private Page<WordSetReponseDTO> wordSets;
}
