package com.bunary.vocab.word.service.impl;


import com.bunary.vocab.word.service.IWordResourceService;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.bunary.vocab.code.ErrorCode;
import com.bunary.vocab.word.dto.response.WordResourceExampleResDTO;
import com.bunary.vocab.word.dto.response.WordResourceImgResDTO;
import com.bunary.vocab.word.dto.response.WordResourceResDTO;
import com.bunary.vocab.exception.ApiException;
import com.bunary.vocab.word.mapper.TermMapper;
import com.bunary.vocab.word.model.WordResource;
import com.bunary.vocab.word.repository.WordResourceRepo;

import lombok.AllArgsConstructor;

@AllArgsConstructor
@Service
@Transactional(readOnly = true)
public class WordResourceService implements IWordResourceService {
    private final WordResourceRepo wordResourceRepo;
    private final TermMapper termMapper;

    private static final String MEDIA_PREFIX = "/images/word_images/";

    @Override
    public List<WordResourceResDTO> search(String keyword) {
        if (keyword == null || keyword.trim().isEmpty() || keyword.trim().length() <= 1) {
            throw new ApiException(ErrorCode.BAD_REQUEST);
        }

        List<WordResource> wordResources = this.wordResourceRepo.search(keyword);

        if (wordResources == null || wordResources.isEmpty()) {
            throw new ApiException(ErrorCode.NOT_FOUND);
        }

        List<WordResourceResDTO> wordResourceResDTOs = wordResources.stream().map((wordResource) -> {
            WordResourceResDTO wordResourceResDTO = this.termMapper.convertToResDTO(wordResource);

            if (wordResource.getWordResourceImgs() != null && !wordResource.getWordResourceImgs().isEmpty()) {
                wordResourceResDTO.setImages(
                        wordResource.getWordResourceImgs()
                                .stream()
                                .map((media) -> {
                                    String url = media.getUrl();
                                    if (url != null && !url.startsWith("http://") && !url.startsWith("https://")) {
                                        url = MEDIA_PREFIX + url;
                                    }
                                    return WordResourceImgResDTO.builder()
                                            .id(media.getId())
                                            .url(url)
                                            .isPrimary(media.getIsPrimary())
                                            .build();
                                }).toList());
            }

            if (wordResource.getWordResourceExamples() != null && !wordResource.getWordResourceExamples().isEmpty()) {
                wordResourceResDTO.setExamples(
                        wordResource.getWordResourceExamples()
                                .stream()
                                .map((ex) -> WordResourceExampleResDTO.builder()
                                        .id(ex.getId())
                                        .sentence(ex.getSentence())
                                        .translation(ex.getTranslation())
                                        .build())
                                .toList());
            }

            return wordResourceResDTO;
        }).toList();

        return wordResourceResDTOs;
    }

    @Override
    public WordResourceResDTO getByWord(String word) {
        if (word == null || word.trim().isEmpty()) {
            throw new ApiException(ErrorCode.BAD_REQUEST);
        }

        WordResource wordResource = this.wordResourceRepo.findByWordIgnoreCase(word.trim())
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND));

        WordResourceResDTO dto = this.termMapper.convertToResDTO(wordResource);

        if (wordResource.getWordResourceImgs() != null && !wordResource.getWordResourceImgs().isEmpty()) {
            dto.setImages(
                    wordResource.getWordResourceImgs()
                            .stream()
                            .map((media) -> {
                                String url = media.getUrl();
                                if (url != null && !url.startsWith("http://") && !url.startsWith("https://")) {
                                    url = MEDIA_PREFIX + url;
                                }
                                return WordResourceImgResDTO.builder()
                                        .id(media.getId())
                                        .url(url)
                                        .isPrimary(media.getIsPrimary())
                                        .build();
                            }).toList());
        }

        if (wordResource.getWordResourceExamples() != null && !wordResource.getWordResourceExamples().isEmpty()) {
            dto.setExamples(
                    wordResource.getWordResourceExamples()
                            .stream()
                            .map((ex) -> WordResourceExampleResDTO.builder()
                                    .id(ex.getId())
                                    .sentence(ex.getSentence())
                                    .translation(ex.getTranslation())
                                    .build())
                            .toList());
        }

        return dto;
    }
}
