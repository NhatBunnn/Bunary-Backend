package com.bunary.vocab.word.service.impl;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.bunary.vocab.code.ErrorCode;
import com.bunary.vocab.exception.ApiException;
import com.bunary.vocab.word.dto.response.MorphemeDetailResDTO;
import com.bunary.vocab.word.dto.response.MorphemeDetailResDTO.MorphemeWordItemDTO;
import com.bunary.vocab.word.dto.response.WordResourceExampleResDTO;
import com.bunary.vocab.word.dto.response.WordResourceImgResDTO;
import com.bunary.vocab.word.dto.response.WordResourceMorphemeResDTO;
import com.bunary.vocab.word.dto.response.WordResourceResDTO;
import com.bunary.vocab.word.dto.response.WordResourceSenseResDTO;
import com.bunary.vocab.word.mapper.TermMapper;
import com.bunary.vocab.word.model.MorphemeResource;
import com.bunary.vocab.word.model.MorphemeType;
import com.bunary.vocab.word.model.WordResource;
import com.bunary.vocab.word.model.WordResourceMorpheme;
import com.bunary.vocab.word.model.WordResourceSense;
import com.bunary.vocab.word.repository.MorphemeResourceRepo;
import com.bunary.vocab.word.repository.WordResourceMorphemeRepo;
import com.bunary.vocab.word.repository.WordResourceRepo;
import com.bunary.vocab.word.repository.WordResourceSenseRepo;
import com.bunary.vocab.word.service.IWordResourceService;

import lombok.AllArgsConstructor;

@AllArgsConstructor
@Service
@Transactional(readOnly = true)
public class WordResourceService implements IWordResourceService {
    private final WordResourceRepo wordResourceRepo;
    private final WordResourceSenseRepo wordResourceSenseRepo;
    private final MorphemeResourceRepo morphemeResourceRepo;
    private final WordResourceMorphemeRepo wordResourceMorphemeRepo;
    private final TermMapper termMapper;

    private static final String MEDIA_PREFIX = "/images/word_images/";

    @Override
    public List<WordResourceResDTO> search(String keyword) {
        if (keyword == null || keyword.trim().isEmpty() || keyword.trim().length() <= 1) {
            throw new ApiException(ErrorCode.BAD_REQUEST);
        }

        List<WordResource> wordResources = this.wordResourceRepo.search(keyword.trim());

        if (wordResources == null || wordResources.isEmpty()) {
            throw new ApiException(ErrorCode.NOT_FOUND);
        }

        String kwLower = keyword.trim().toLowerCase();
        return wordResources.stream()
                .sorted(Comparator.comparing((WordResource w) -> !w.getWord().equalsIgnoreCase(kwLower))
                        .thenComparingInt(w -> w.getWord().length()))
                .limit(20)
                .map(this::enrichDto)
                .toList();
    }

    @Override
    public WordResourceResDTO getByWord(String word) {
        if (word == null || word.trim().isEmpty()) {
            throw new ApiException(ErrorCode.BAD_REQUEST);
        }

        WordResource wordResource = this.wordResourceRepo.findByWordIgnoreCase(word.trim())
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND));

        return enrichDto(wordResource);
    }

    @Override
    public List<WordResourceMorphemeResDTO> listMorphemes(String type) {
        List<MorphemeResource> items;
        if (type != null && !type.isBlank() && !"ALL".equalsIgnoreCase(type)) {
            try {
                MorphemeType parsed = MorphemeType.valueOf(type.trim().toUpperCase());
                items = morphemeResourceRepo.findByTypeOrderByTokenAsc(parsed);
            } catch (IllegalArgumentException ex) {
                throw new ApiException(ErrorCode.BAD_REQUEST);
            }
        } else {
            items = morphemeResourceRepo.findAll();
        }

        // Gộp trùng theo (token, type) để hiển thị danh sách chọn gọn gàng
        Map<String, MorphemeResource> uniqueMap = new LinkedHashMap<>();
        for (MorphemeResource mr : items) {
            if (mr.getType() == MorphemeType.ROOT) {
                continue;
            }
            uniqueMap.putIfAbsent(mr.getToken() + "::" + mr.getType(), mr);
        }

        return uniqueMap.values().stream()
                .limit(100)
                .map(mr -> WordResourceMorphemeResDTO.builder()
                        .morphemeId(mr.getId())
                        .tokenText(mr.getToken())
                        .morphemeType(mr.getType().name())
                        .variant(mr.getVariant())
                        .build())
                .toList();
    }

    @Override
    public MorphemeDetailResDTO getMorphemeDetail(String token) {
        if (token == null || token.trim().isEmpty()) {
            throw new ApiException(ErrorCode.BAD_REQUEST);
        }

        List<MorphemeResource> matched = morphemeResourceRepo.findByTokenIgnoreCase(token.trim());
        if (matched.isEmpty()) {
            throw new ApiException(ErrorCode.NOT_FOUND);
        }

        MorphemeResource primary = matched.get(0);
        List<String> variants = matched.stream()
                .map(MorphemeResource::getVariant)
                .filter(v -> v != null && !v.isBlank())
                .distinct()
                .toList();

        Map<Long, WordResource> uniqueWords = new LinkedHashMap<>();
        for (MorphemeResource mr : matched) {
            List<WordResourceMorpheme> links = wordResourceMorphemeRepo.findByMorphemeResourceId(mr.getId());
            for (WordResourceMorpheme link : links) {
                WordResource wr = link.getWordResource();
                if (wr != null) {
                    uniqueWords.putIfAbsent(wr.getId(), wr);
                }
            }
        }

        List<MorphemeWordItemDTO> wordItems = uniqueWords.values().stream()
                .limit(60)
                .map(wr -> {
                    List<WordResourceMorpheme> parts = wordResourceMorphemeRepo
                            .findByWordResourceIdOrderByPositionAsc(wr.getId());
                    String formula = parts.stream()
                            .map(WordResourceMorpheme::getTokenText)
                            .collect(Collectors.joining(" + "));
                    return MorphemeWordItemDTO.builder()
                            .id(wr.getId())
                            .word(wr.getWord())
                            .meaning(wr.getMeaning())
                            .cefrLevel(wr.getCefrLevel())
                            .partOfSpeech(wr.getPartOfSpeech())
                            .formula(formula)
                            .build();
                })
                .toList();

        return MorphemeDetailResDTO.builder()
                .token(primary.getToken())
                .type(primary.getType().name())
                .variants(variants)
                .words(wordItems)
                .build();
    }

    private WordResourceResDTO enrichDto(WordResource wordResource) {
        WordResourceResDTO dto = this.termMapper.convertToResDTO(wordResource);
        dto.setSummaryVi(wordResource.getSummaryVi());
        dto.setCefrLevel(wordResource.getCefrLevel());
        dto.setIpaUk(wordResource.getIpaUk());
        dto.setIpaUs(wordResource.getIpaUs());
        dto.setAudioUk(wordResource.getAudioUk());
        dto.setAudioUs(wordResource.getAudioUs());
        dto.setAltMeaningsJson(wordResource.getAltMeaningsJson());
        dto.setFormsJson(wordResource.getFormsJson());
        dto.setCollocationsJson(wordResource.getCollocationsJson());
        dto.setWordFamilyJson(wordResource.getWordFamilyJson());

        if (wordResource.getWordResourceImgs() != null && !wordResource.getWordResourceImgs().isEmpty()) {
            dto.setImages(
                    wordResource.getWordResourceImgs().stream().map((media) -> {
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
                    wordResource.getWordResourceExamples().stream()
                            .map((ex) -> WordResourceExampleResDTO.builder()
                                    .id(ex.getId())
                                    .sentence(ex.getSentence())
                                    .translation(ex.getTranslation())
                                    .build())
                            .toList());
        }

        List<WordResourceSense> senses = wordResourceSenseRepo
                .findByWordResourceIdOrderByPartOfSpeechAscSortOrderAsc(wordResource.getId());
        if (senses != null && !senses.isEmpty()) {
            dto.setSenses(senses.stream()
                    .map(s -> WordResourceSenseResDTO.builder()
                            .id(s.getId())
                            .partOfSpeech(s.getPartOfSpeech())
                            .sortOrder(s.getSortOrder())
                            .definitionEn(s.getDefinitionEn())
                            .definitionVi(s.getDefinitionVi())
                            .exampleEn(s.getExampleEn())
                            .exampleVi(s.getExampleVi())
                            .synonymsJson(s.getSynonymsJson())
                            .antonymsJson(s.getAntonymsJson())
                            .build())
                    .toList());
        } else {
            dto.setSenses(new ArrayList<>());
        }

        List<WordResourceMorpheme> morphemes = wordResourceMorphemeRepo
                .findByWordResourceIdOrderByPositionAsc(wordResource.getId());
        if (morphemes != null && !morphemes.isEmpty()) {
            dto.setMorphemes(morphemes.stream()
                    .map(m -> WordResourceMorphemeResDTO.builder()
                            .id(m.getId())
                            .tokenText(m.getTokenText())
                            .role(m.getRole())
                            .position(m.getPosition())
                            .morphemeId(m.getMorphemeResource() != null ? m.getMorphemeResource().getId() : null)
                            .morphemeType(m.getMorphemeResource() != null ? m.getMorphemeResource().getType().name() : null)
                            .variant(m.getMorphemeResource() != null ? m.getMorphemeResource().getVariant() : null)
                            .note(m.getMorphemeResource() != null ? m.getMorphemeResource().getNote() : null)
                            .linkedWordId(m.getLinkedWordResource() != null ? m.getLinkedWordResource().getId() : null)
                            .linkedWord(m.getLinkedWordResource() != null ? m.getLinkedWordResource().getWord() : null)
                            .linkedWordMeaning(m.getLinkedWordResource() != null ? m.getLinkedWordResource().getMeaning() : null)
                            .build())
                    .filter(Objects::nonNull)
                    .toList());
        } else {
            dto.setMorphemes(new ArrayList<>());
        }

        // Gom thêm họ từ từ bảng word_resource_morphemes (các từ cùng chung từ gốc)
        Map<Long, WordResource> familyMap = new LinkedHashMap<>();
        // 1. Các từ khác trỏ tới từ hiện tại
        for (WordResourceMorpheme link : wordResourceMorphemeRepo.findByLinkedWordResourceId(wordResource.getId())) {
            if (link.getWordResource() != null) {
                familyMap.putIfAbsent(link.getWordResource().getId(), link.getWordResource());
            }
        }
        // 2. Nếu từ hiện tại trỏ tới 1 từ gốc -> lấy từ gốc đó + các từ anh em cùng trỏ tới từ gốc đó
        if (morphemes != null) {
            for (WordResourceMorpheme m : morphemes) {
                WordResource root = m.getLinkedWordResource();
                if (root != null) {
                    familyMap.putIfAbsent(root.getId(), root);
                    for (WordResourceMorpheme sibling : wordResourceMorphemeRepo.findByLinkedWordResourceId(root.getId())) {
                        if (sibling.getWordResource() != null) {
                            familyMap.putIfAbsent(sibling.getWordResource().getId(), sibling.getWordResource());
                        }
                    }
                }
            }
        }
        familyMap.remove(wordResource.getId());

        dto.setRelatedFamily(
                familyMap.values().stream()
                        .limit(20)
                        .map(fw -> MorphemeWordItemDTO.builder()
                                .id(fw.getId())
                                .word(fw.getWord())
                                .meaning(fw.getMeaning())
                                .cefrLevel(fw.getCefrLevel())
                                .partOfSpeech(fw.getPartOfSpeech())
                                .build())
                        .toList());

        return dto;
    }
}
