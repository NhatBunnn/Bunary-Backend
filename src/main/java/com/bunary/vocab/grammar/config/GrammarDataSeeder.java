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
                java.util.Set<String> seedStts = seeds.stream()
                        .map(SeedCollection::getStt)
                        .collect(java.util.stream.Collectors.toSet());
                int deleted = 0;
                for (GrammarCollection existingCol : new ArrayList<>(collectionRepository.findAll())) {
                    if (!seedStts.contains(existingCol.getStt())) {
                        collectionRepository.delete(existingCol);
                        deleted++;
                    }
                }
                if (deleted > 0) {
                    collectionRepository.flush();
                }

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

                    if (!java.util.Objects.equals(col.getStageCode(), sc.getStageCode())) {
                        col.setStageCode(sc.getStageCode());
                        dirty = true;
                    }
                    if (!java.util.Objects.equals(col.getEn(), sc.getEn())) {
                        col.setEn(sc.getEn());
                        dirty = true;
                    }
                    if (!java.util.Objects.equals(col.getVi(), sc.getVi())) {
                        col.setVi(sc.getVi());
                        dirty = true;
                    }
                    if (!java.util.Objects.equals(col.getScope(), sc.getScope())) {
                        col.setScope(sc.getScope());
                        dirty = true;
                    }
                    if (sc.getSortOrder() != null && !java.util.Objects.equals(col.getSortOrder(), sc.getSortOrder())) {
                        col.setSortOrder(sc.getSortOrder());
                        dirty = true;
                    }
                    if (Boolean.TRUE.equals(sc.getIsPublished()) && !Boolean.TRUE.equals(col.getIsPublished())) {
                        col.setIsPublished(true);
                        dirty = true;
                    }
                    if (!java.util.Objects.equals(col.getGroupsJson(), sc.getGroups())) {
                        col.setGroupsJson(sc.getGroups());
                        dirty = true;
                    }

                    if (sc.getLessons() != null) {
                        List<String> seedSlugs = sc.getLessons().stream()
                                .map(SeedLesson::getSlug)
                                .toList();
                        List<String> dbSlugs = col.getLessons().stream()
                                .map(GrammarLesson::getSlug)
                                .toList();

                        boolean slugsDiffer = !seedSlugs.equals(dbSlugs);
                        boolean lessonContentChanged = !slugsDiffer && sc.getLessons().stream().anyMatch(sl ->
                                col.getLessons().stream()
                                        .filter(l -> sl.getSlug().equals(l.getSlug()))
                                        .findFirst()
                                        .map(l -> !java.util.Objects.equals(sl.getEn(), l.getEn())
                                                || !java.util.Objects.equals(sl.getVi(), l.getVi())
                                                || !java.util.Objects.equals(sl.getIntro(), l.getIntro())
                                                || !java.util.Objects.equals(sl.getFormula(), l.getFormula())
                                                || (sl.getSections() != null && l.getSections() != null
                                                    && sl.getSections().size() != l.getSections().size())
                                                || (sl.getCanonicalExercises() != null && l.getCanonicalExercisesJson() != null
                                                    && (sl.getCanonicalExercises().size() != l.getCanonicalExercisesJson().size()
                                                        || (!sl.getCanonicalExercises().isEmpty() && !l.getCanonicalExercisesJson().isEmpty()
                                                            && !java.util.Objects.equals(
                                                                sl.getCanonicalExercises().get(0).get("sentence"),
                                                                l.getCanonicalExercisesJson().get(0).get("sentence"))))))
                                        .orElse(true)
                        );

                        if (slugsDiffer || lessonContentChanged) {
                            col.getLessons().clear();
                            collectionRepository.flush();
                            for (SeedLesson sl : sc.getLessons()) {
                                col.getLessons().add(toLessonEntity(col, sl));
                            }
                            dirty = true;
                        } else {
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
                    }

                    if (dirty) {
                        collectionRepository.save(col);
                        updated++;
                    }
                }
                if (created > 0 || updated > 0 || deleted > 0) {
                    log.info("Synced grammar seed into DB: {} created, {} updated, {} deleted", created, updated, deleted);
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
