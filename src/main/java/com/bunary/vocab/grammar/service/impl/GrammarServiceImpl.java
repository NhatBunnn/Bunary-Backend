package com.bunary.vocab.grammar.service.impl;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.bunary.vocab.grammar.dto.GrammarCollectionDTO;
import com.bunary.vocab.grammar.dto.GrammarLessonDTO;
import com.bunary.vocab.grammar.dto.GrammarSectionDTO;
import com.bunary.vocab.grammar.model.GrammarCollection;
import com.bunary.vocab.grammar.model.GrammarLesson;
import com.bunary.vocab.grammar.model.GrammarSection;
import com.bunary.vocab.grammar.repository.GrammarCollectionRepository;
import com.bunary.vocab.grammar.service.GrammarService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class GrammarServiceImpl implements GrammarService {

    private final GrammarCollectionRepository collectionRepository;

    @Override
    @Transactional(readOnly = true)
    public List<GrammarCollectionDTO> getPublishedCollections() {
        return collectionRepository.findByIsPublishedTrueOrderBySortOrderAscSttAsc()
                .stream()
                .map(c -> toDTO(c, false))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public GrammarCollectionDTO getPublishedCollectionByStt(String stt) {
        GrammarCollection col = collectionRepository.findBySttAndIsPublishedTrue(stt)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Không tìm thấy chủ đề ngữ pháp: " + stt));
        return toDTO(col, true);
    }

    @Override
    @Transactional(readOnly = true)
    public List<GrammarCollectionDTO> getAllCollectionsForAdmin() {
        return collectionRepository.findAllByOrderBySortOrderAscSttAsc()
                .stream()
                .map(c -> toDTO(c, true))
                .toList();
    }

    @Override
    @Transactional
    public GrammarCollectionDTO upsertCollection(String stt, GrammarCollectionDTO dto) {
        String targetStt = (stt != null && !stt.isBlank()) ? stt : dto.getStt();
        if (targetStt == null || targetStt.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Thiếu mã stt");
        }

        GrammarCollection col = collectionRepository.findByStt(targetStt)
                .orElseGet(() -> {
                    GrammarCollection created = new GrammarCollection();
                    created.setStt(targetStt);
                    created.setSortOrder((int) collectionRepository.count() + 1);
                    return created;
                });

        col.setStageCode(dto.getStageId() != null ? dto.getStageId() : "stage-1");
        col.setEn(dto.getEn() != null ? dto.getEn() : "");
        col.setVi(dto.getVi() != null ? dto.getVi() : "");
        col.setScope(dto.getScope());
        col.setGroupsJson(dto.getGroups());
        if (dto.getPublished() != null) {
            col.setIsPublished(dto.getPublished());
        }
        if (dto.getSortOrder() != null) {
            col.setSortOrder(dto.getSortOrder());
        }

        // Sync lessons & sections (flush clear first to avoid uk_gl_col_slug duplicate on re-insert)
        if (!col.getLessons().isEmpty()) {
            col.getLessons().clear();
            collectionRepository.saveAndFlush(col);
        }
        if (dto.getLessons() != null) {
            int lessonIdx = 1;
            for (GrammarLessonDTO lDto : dto.getLessons()) {
                GrammarLesson lesson = GrammarLesson.builder()
                        .collection(col)
                        .slug(lDto.getId() != null && !lDto.getId().isBlank() ? lDto.getId() : "lesson-" + lessonIdx)
                        .orderLabel(lDto.getOrder() != null ? lDto.getOrder() : String.format("%02d", lessonIdx))
                        .groupKey(lDto.getGroup())
                        .groupLabel(lDto.getGroupLabel())
                        .en(lDto.getEn() != null ? lDto.getEn() : "")
                        .vi(lDto.getVi() != null ? lDto.getVi() : "")
                        .formula(lDto.getFormula())
                        .intro(lDto.getIntro())
                        .contentHtml(lDto.getContentHtml())
                        .xraySentencesJson(lDto.getXraySentences())
                        .posLegendJson(lDto.getPosLegend())
                        .canonicalExercisesJson(lDto.getCanonicalExercises())
                        .enabledModesJson(lDto.getEnabledModes())
                        .sortOrder(lessonIdx++)
                        .sections(new ArrayList<>())
                        .build();

                if (lDto.getSections() != null) {
                    int secIdx = 1;
                    for (GrammarSectionDTO sDto : lDto.getSections()) {
                        GrammarSection sec = GrammarSection.builder()
                                .lesson(lesson)
                                .sectionKey(sDto.getKey() != null && !sDto.getKey().isBlank()
                                        ? sDto.getKey()
                                        : "part" + secIdx)
                                .badge(sDto.getBadge() != null ? sDto.getBadge() : "Phần " + secIdx)
                                .title(sDto.getTitle() != null ? sDto.getTitle() : "")
                                .summary(sDto.getSummary())
                                .quizLabel(sDto.getQuizLabel())
                                .itemsJson(sDto.getItems() != null ? sDto.getItems() : Collections.emptyList())
                                .sortOrder(secIdx++)
                                .build();
                        lesson.getSections().add(sec);
                    }
                }
                col.getLessons().add(lesson);
            }
        }

        GrammarCollection saved = collectionRepository.save(col);
        return toDTO(saved, true);
    }

    @Override
    @Transactional
    public GrammarCollectionDTO togglePublish(String stt) {
        GrammarCollection col = collectionRepository.findByStt(stt)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Không tìm thấy chủ đề ngữ pháp: " + stt));
        col.setIsPublished(!Boolean.TRUE.equals(col.getIsPublished()));
        return toDTO(collectionRepository.save(col), true);
    }

    @Override
    @Transactional
    public void deleteCollection(String stt) {
        GrammarCollection col = collectionRepository.findByStt(stt)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Không tìm thấy chủ đề ngữ pháp: " + stt));
        collectionRepository.delete(col);
    }

    private GrammarCollectionDTO toDTO(GrammarCollection col, boolean includeDeepSections) {
        List<GrammarLessonDTO> lessonDTOs = col.getLessons().stream()
                .map(l -> GrammarLessonDTO.builder()
                        .dbId(l.getId())
                        .id(l.getSlug())
                        .order(l.getOrderLabel())
                        .group(l.getGroupKey())
                        .groupLabel(l.getGroupLabel())
                        .en(l.getEn())
                        .vi(l.getVi())
                        .formula(l.getFormula())
                        .intro(l.getIntro())
                        .contentHtml(includeDeepSections ? l.getContentHtml() : null)
                        .xraySentences(includeDeepSections ? l.getXraySentencesJson() : null)
                        .posLegend(includeDeepSections ? l.getPosLegendJson() : null)
                        .canonicalExercises(includeDeepSections ? l.getCanonicalExercisesJson() : null)
                        .enabledModes(includeDeepSections ? l.getEnabledModesJson() : null)
                        .sections(includeDeepSections
                                ? l.getSections().stream()
                                        .map(s -> GrammarSectionDTO.builder()
                                                .key(s.getSectionKey())
                                                .badge(s.getBadge())
                                                .title(s.getTitle())
                                                .summary(s.getSummary())
                                                .quizLabel(s.getQuizLabel())
                                                .items(s.getItemsJson())
                                                .build())
                                        .toList()
                                : Collections.emptyList())
                        .build())
                .toList();

        return GrammarCollectionDTO.builder()
                .dbId(col.getId())
                .stt(col.getStt())
                .stageId(col.getStageCode())
                .en(col.getEn())
                .vi(col.getVi())
                .scope(col.getScope())
                .published(col.getIsPublished())
                .sortOrder(col.getSortOrder())
                .groups(col.getGroupsJson())
                .lessons(lessonDTOs)
                .build();
    }
}
