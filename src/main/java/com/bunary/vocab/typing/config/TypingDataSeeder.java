package com.bunary.vocab.typing.config;

import java.io.InputStream;
import java.util.List;

import org.springframework.boot.CommandLineRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.bunary.vocab.typing.dto.TypingTopicDTO;
import com.bunary.vocab.typing.model.TypingTopic;
import com.bunary.vocab.typing.repository.TypingTopicRepository;
import com.bunary.vocab.typing.service.TypingService;
import com.fasterxml.jackson.databind.ObjectMapper;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
@RequiredArgsConstructor
public class TypingDataSeeder implements CommandLineRunner {

    private static final List<String> DEFAULT_TOPIC_SLUGS = List.of("travel", "shopping", "food", "work");

    private final TypingTopicRepository topicRepository;
    private final TypingService typingService;
    private final ObjectMapper objectMapper;

    @Override
    @Transactional
    public void run(String... args) {
        for (String slug : DEFAULT_TOPIC_SLUGS) {
            boolean needsSeed = topicRepository.findBySlug(slug)
                    .map(topic -> topicNeedsUpgrade(slug, topic))
                    .orElse(true);

            if (needsSeed) {
                seedTopicFromJson(slug);
            }
        }
    }

    private boolean topicNeedsUpgrade(String slug, TypingTopic topic) {
        if (topic.getLessons().size() != 9
                || topic.getLessons().stream().anyMatch(l -> l.getSentences().size() < 30)) {
            return true;
        }
        if ("travel".equals(slug)) {
            return topic.getLessons().stream()
                    .filter(l -> "booking-a-hotel".equals(l.getSlug()))
                    .findFirst()
                    .map(l -> l.getSentences().stream().findFirst()
                            .map(s -> !"I want a single room.".equals(s.getContentEn()))
                            .orElse(true))
                    .orElse(true);
        }
        return false;
    }

    private void seedTopicFromJson(String slug) {
        String resourcePath = "seed/" + slug + "_typing_seed.json";
        try (InputStream is = new ClassPathResource(resourcePath).getInputStream()) {
            TypingTopicDTO topicDto = objectMapper.readValue(is, TypingTopicDTO.class);
            log.info("Seeding 9 lessons (270 CEFR-calibrated sentences) for '{}' from {}...", slug, resourcePath);
            typingService.upsertTopic(slug, topicDto);
        } catch (Exception e) {
            log.error("Failed to seed {}", resourcePath, e);
        }
    }
}
