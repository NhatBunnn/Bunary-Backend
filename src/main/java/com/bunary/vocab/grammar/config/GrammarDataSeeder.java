package com.bunary.vocab.grammar.config;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.bunary.vocab.grammar.model.GrammarCollection;
import com.bunary.vocab.grammar.model.GrammarLesson;
import com.bunary.vocab.grammar.model.GrammarSection;
import com.bunary.vocab.grammar.repository.GrammarCollectionRepository;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
@RequiredArgsConstructor
public class GrammarDataSeeder implements ApplicationRunner {

    private final GrammarCollectionRepository collectionRepository;
    private final ObjectMapper objectMapper;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        ClassPathResource resource = new ClassPathResource("seed/grammar_seed.json");
        if (!resource.exists()) {
            log.warn("Grammar seed file not found: seed/grammar_seed.json");
            return;
        }

        try (InputStream is = resource.getInputStream()) {
            List<SeedCollection> seeds = objectMapper.readValue(is, new TypeReference<>() {});

            if (collectionRepository.count() > 0) {
                int created = 0;
                int updated = 0;
                for (SeedCollection sc : seeds) {
                    var existingOpt = collectionRepository.findByStt(sc.getStt());
                    if (existingOpt.isEmpty()) {
                        collectionRepository.save(toCollectionEntity(sc));
                        created++;
                        continue;
                    }

                    GrammarCollection col = existingOpt.get();
                    boolean dirty = false;

                    if (Boolean.TRUE.equals(sc.getIsPublished()) && !Boolean.TRUE.equals(col.getIsPublished())) {
                        col.setIsPublished(true);
                        dirty = true;
                    }
                    if (col.getGroupsJson() == null && sc.getGroups() != null) {
                        col.setGroupsJson(sc.getGroups());
                        dirty = true;
                    }

                    if (sc.getLessons() != null) {
                        for (SeedLesson sl : sc.getLessons()) {
                            var existingLessonOpt = col.getLessons().stream()
                                    .filter(l -> sl.getSlug().equals(l.getSlug()))
                                    .findFirst();
                            if (existingLessonOpt.isEmpty()) {
                                col.getLessons().add(toLessonEntity(col, sl));
                                dirty = true;
                                continue;
                            }

                            GrammarLesson lesson = existingLessonOpt.get();
                            if ((lesson.getSections() == null || lesson.getSections().isEmpty())
                                    && sl.getSections() != null && !sl.getSections().isEmpty()) {
                                int secIdx = 1;
                                for (SeedSection ss : sl.getSections()) {
                                    lesson.getSections().add(toSectionEntity(lesson, ss, secIdx++));
                                }
                                dirty = true;
                            }
                            if (sl.getCanonicalExercises() != null && !sl.getCanonicalExercises().isEmpty()
                                    && (lesson.getCanonicalExercisesJson() == null
                                            || lesson.getCanonicalExercisesJson().size() < sl.getCanonicalExercises().size())) {
                                lesson.setCanonicalExercisesJson(sl.getCanonicalExercises());
                                dirty = true;
                            }
                            if ((lesson.getEnabledModesJson() == null || lesson.getEnabledModesJson().isEmpty())
                                    && sl.getEnabledModes() != null && !sl.getEnabledModes().isEmpty()) {
                                lesson.setEnabledModesJson(sl.getEnabledModes());
                                dirty = true;
                            }
                        }
                    }

                    if (dirty) {
                        collectionRepository.save(col);
                        updated++;
                    }
                }
                if (created > 0 || updated > 0) {
                    log.info("Synced grammar seed into DB: {} created, {} updated", created, updated);
                }
                return;
            }

            List<GrammarCollection> entities = new ArrayList<>();
            for (SeedCollection sc : seeds) {
                entities.add(toCollectionEntity(sc));
            }

            collectionRepository.saveAll(entities);
            log.info("Seeded {} grammar collections into DB", entities.size());
        } catch (Exception e) {
            log.error("Failed to seed grammar data", e);
        }
    }

    private GrammarCollection toCollectionEntity(SeedCollection sc) {
        GrammarCollection col = GrammarCollection.builder()
                .stt(sc.getStt())
                .stageCode(sc.getStageCode())
                .en(sc.getEn())
                .vi(sc.getVi())
                .scope(sc.getScope())
                .groupsJson(sc.getGroups())
                .isPublished(Boolean.TRUE.equals(sc.getIsPublished()))
                .sortOrder(sc.getSortOrder() != null ? sc.getSortOrder() : 0)
                .lessons(new ArrayList<>())
                .build();

        if (sc.getLessons() != null) {
            for (SeedLesson sl : sc.getLessons()) {
                col.getLessons().add(toLessonEntity(col, sl));
            }
        }
        return col;
    }

    private GrammarSection toSectionEntity(GrammarLesson lesson, SeedSection ss, int fallbackSort) {
        return GrammarSection.builder()
                .lesson(lesson)
                .sectionKey(ss.getSectionKey())
                .badge(ss.getBadge())
                .title(ss.getTitle())
                .summary(ss.getSummary())
                .quizLabel(ss.getQuizLabel())
                .itemsJson(ss.getItems() != null ? ss.getItems() : Collections.emptyList())
                .sortOrder(ss.getSortOrder() != null ? ss.getSortOrder() : fallbackSort)
                .build();
    }

    private GrammarLesson toLessonEntity(GrammarCollection col, SeedLesson sl) {
        GrammarLesson lesson = GrammarLesson.builder()
                .collection(col)
                .slug(sl.getSlug())
                .orderLabel(sl.getOrderLabel() != null ? sl.getOrderLabel() : "01")
                .groupKey(sl.getGroupKey())
                .groupLabel(sl.getGroupLabel())
                .en(sl.getEn())
                .vi(sl.getVi())
                .formula(sl.getFormula())
                .intro(sl.getIntro())
                .contentHtml(sl.getContentHtml())
                .xraySentencesJson(sl.getXraySentences())
                .posLegendJson(sl.getPosLegend())
                .canonicalExercisesJson(sl.getCanonicalExercises())
                .enabledModesJson(sl.getEnabledModes())
                .sortOrder(sl.getSortOrder() != null ? sl.getSortOrder() : 1)
                .sections(new ArrayList<>())
                .build();

        if (sl.getSections() != null) {
            int secIdx = 1;
            for (SeedSection ss : sl.getSections()) {
                lesson.getSections().add(toSectionEntity(lesson, ss, secIdx++));
            }
        }
        return lesson;
    }

    @Data
    private static class SeedCollection {
        private String stt;
        private String stageCode;
        private String en;
        private String vi;
        private String scope;
        private Boolean isPublished;
        private Integer sortOrder;
        private List<Map<String, Object>> groups;
        private List<SeedLesson> lessons;
    }

    @Data
    private static class SeedLesson {
        private String slug;
        private String orderLabel;
        private String groupKey;
        private String groupLabel;
        private String en;
        private String vi;
        private String formula;
        private String intro;
        private String contentHtml;
        private List<Map<String, Object>> xraySentences;
        private List<Map<String, Object>> posLegend;
        private List<Map<String, Object>> canonicalExercises;
        private List<String> enabledModes;
        private Integer sortOrder;
        private List<SeedSection> sections;
    }

    @Data
    private static class SeedSection {
        private String sectionKey;
        private String badge;
        private String title;
        private String summary;
        private String quizLabel;
        private List<Map<String, Object>> items;
        private Integer sortOrder;
    }
}
