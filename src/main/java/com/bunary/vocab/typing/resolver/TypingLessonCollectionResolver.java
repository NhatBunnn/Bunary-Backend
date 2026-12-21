package com.bunary.vocab.typing.resolver;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.stereotype.Component;

import com.bunary.vocab.code.ErrorCode;
import com.bunary.vocab.collection.model.enums.CollectionItemAvailability;
import com.bunary.vocab.collection.model.enums.CollectionItemType;
import com.bunary.vocab.collection.resolver.CollectionItemResolvedData;
import com.bunary.vocab.collection.resolver.CollectionItemResolver;
import com.bunary.vocab.exception.ApiException;
import com.bunary.vocab.typing.model.TypingLesson;
import com.bunary.vocab.typing.repository.TypingLessonRepository;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class TypingLessonCollectionResolver implements CollectionItemResolver {

    private static final String STANDALONE_TOPIC_KEY = "__standalone__";

    private final TypingLessonRepository typingLessonRepository;

    @Override
    public CollectionItemType getType() {
        return CollectionItemType.TYPING_LESSON;
    }

    @Override
    public String resolveSnapshotTitleAndValidate(Long itemId, UUID currentUserId, boolean isAdmin) {
        TypingLesson lesson = typingLessonRepository.findById(itemId)
                .orElseThrow(() -> new ApiException(ErrorCode.ID_NOT_FOUND));

        if (!isAccessible(lesson, currentUserId, isAdmin)) {
            throw new ApiException(ErrorCode.FORBIDDEN);
        }

        return lesson.getTitle();
    }

    @Override
    public Map<Long, CollectionItemResolvedData> resolveBatch(List<Long> itemIds, UUID viewerUserId, boolean isAdmin) {
        Map<Long, CollectionItemResolvedData> result = new HashMap<>();
        if (itemIds == null || itemIds.isEmpty()) {
            return result;
        }

        List<TypingLesson> lessons = typingLessonRepository.findAllWithTopicByIdIn(itemIds);
        for (TypingLesson lesson : lessons) {
            if (!isAccessible(lesson, viewerUserId, isAdmin)) {
                result.put(lesson.getId(), CollectionItemResolvedData.builder()
                        .availability(CollectionItemAvailability.PRIVATE)
                        .build());
                continue;
            }

            String topicSlug = lesson.getTopic() != null ? lesson.getTopic().getSlug() : STANDALONE_TOPIC_KEY;
            String topicName = lesson.getTopic() != null
                    ? (lesson.getTopic().getTitleVi() != null ? lesson.getTopic().getTitleVi() : lesson.getTopic().getTitle())
                    : null;

            Map<String, Object> meta = new HashMap<>();
            meta.put("cefrLevel", lesson.getCefrLevel());
            meta.put("levelGroup", lesson.getLevelGroup());
            if (topicName != null) {
                meta.put("topicTitle", topicName);
            }

            result.put(lesson.getId(), CollectionItemResolvedData.builder()
                    .availability(CollectionItemAvailability.AVAILABLE)
                    .title(lesson.getTitle())
                    .subtitle(topicName)
                    .slug(lesson.getSlug())
                    .route("/sentence-typing/" + topicSlug + "/" + lesson.getSlug())
                    .meta(meta)
                    .build());
        }

        return result;
    }

    private boolean isAccessible(TypingLesson lesson, UUID viewerUserId, boolean isAdmin) {
        if (isAdmin) {
            return true;
        }
        if (viewerUserId != null && viewerUserId.equals(lesson.getOwnerId())) {
            return true;
        }
        if (!Boolean.TRUE.equals(lesson.getIsPublished())) {
            return false;
        }
        String vis = lesson.getVisibility();
        return "PUBLIC".equalsIgnoreCase(vis) || "SYSTEM".equalsIgnoreCase(vis);
    }
}
