package com.bunary.vocab.ai.service;

import java.util.List;
import java.util.UUID;

import com.bunary.vocab.ai.dto.request.SuggestWordsReqDTO;
import com.bunary.vocab.ai.dto.response.AiUsageResDTO;
import com.bunary.vocab.ai.dto.response.AutoFillResDTO;
import com.bunary.vocab.ai.dto.response.SuggestWordsResDTO;

public interface IAiUsageService {
    AiUsageResDTO getUsage();

    AiUsageResDTO buyCredits(int credits);

    AutoFillResDTO autoFill(List<String> terms);

    SuggestWordsResDTO suggestWords(SuggestWordsReqDTO req);

    SuggestWordsResDTO suggestWordsForUser(UUID userId, SuggestWordsReqDTO req);
}

