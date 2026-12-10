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
                // Ensure past-simple is added to collection 15 if missing
                collectionRepository.findByStt("15").ifPresent(col15 -> {
                    boolean hasPast = col15.getLessons().stream()
                            .anyMatch(l -> "past-simple".equals(l.getSlug()));
                    if (!hasPast) {
                        seeds.stream()
                                .filter(sc -> "15".equals(sc.getStt()))
                                .findFirst()
                                .ifPresent(sc15 -> {
                                    sc15.getLessons().stream()
                                            .filter(sl -> "past-simple".equals(sl.getSlug()))
                                            .findFirst()
                                            .ifPresent(sl -> {
                                                col15.getLessons().add(toLessonEntity(col15, sl));
                                                collectionRepository.save(col15);
                                                log.info("Added past-simple lesson to collection 15");
                                            });
                                });
                    }
                });
                return;
            }

            List<GrammarCollection> entities = new ArrayList<>();
            for (SeedCollection sc : seeds) {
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
                entities.add(col);
            }

            collectionRepository.saveAll(entities);
            log.info("Seeded {} grammar collections (published: 01, 15)", entities.size());
        } catch (Exception e) {
            log.error("Failed to seed grammar data", e);
        }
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
                .sortOrder(sl.getSortOrder() != null ? sl.getSortOrder() : 1)
                .sections(new ArrayList<>())
                .build();

        if (sl.getSections() != null) {
            for (SeedSection ss : sl.getSections()) {
                GrammarSection sec = GrammarSection.builder()
                        .lesson(lesson)
                        .sectionKey(ss.getSectionKey())
                        .badge(ss.getBadge())
                        .title(ss.getTitle())
                        .summary(ss.getSummary())
                        .quizLabel(ss.getQuizLabel())
                        .itemsJson(ss.getItems() != null ? ss.getItems() : Collections.emptyList())
                        .sortOrder(ss.getSortOrder() != null ? ss.getSortOrder() : 1)
                        .build();
                lesson.getSections().add(sec);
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
