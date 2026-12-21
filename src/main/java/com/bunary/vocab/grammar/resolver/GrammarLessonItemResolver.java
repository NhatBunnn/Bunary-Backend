package com.bunary.vocab.grammar.resolver;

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
import com.bunary.vocab.grammar.model.GrammarLesson;
import com.bunary.vocab.grammar.repository.GrammarLessonRepository;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class GrammarLessonItemResolver implements CollectionItemResolver {

    private final GrammarLessonRepository grammarLessonRepository;

    @Override
    public CollectionItemType getType() {
        return CollectionItemType.GRAMMAR_LESSON;
    }

    @Override
    public String resolveSnapshotTitleAndValidate(Long itemId, UUID currentUserId, boolean isAdmin) {
        GrammarLesson lesson = grammarLessonRepository.findById(itemId)
                .orElseThrow(() -> new ApiException(ErrorCode.ID_NOT_FOUND));

        if (!isAccessible(lesson, isAdmin)) {
            throw new ApiException(ErrorCode.FORBIDDEN);
        }

        return lesson.getVi() != null && !lesson.getVi().isBlank() ? lesson.getVi() : lesson.getEn();
    }

    @Override
    public Map<Long, CollectionItemResolvedData> resolveBatch(List<Long> itemIds, UUID viewerUserId, boolean isAdmin) {
        Map<Long, CollectionItemResolvedData> result = new HashMap<>();
        if (itemIds == null || itemIds.isEmpty()) {
            return result;
        }

        List<GrammarLesson> lessons = grammarLessonRepository.findAllWithCollectionByIdIn(itemIds);
        for (GrammarLesson lesson : lessons) {
            if (!isAccessible(lesson, isAdmin)) {
                result.put(lesson.getId(), CollectionItemResolvedData.builder()
                        .availability(CollectionItemAvailability.PRIVATE)
                        .build());
                continue;
            }

            String stt = lesson.getCollection() != null ? lesson.getCollection().getStt() : "";
            String colTitle = lesson.getCollection() != null ? lesson.getCollection().getVi() : null;

            Map<String, Object> meta = new HashMap<>();
            meta.put("orderLabel", lesson.getOrderLabel());
            meta.put("titleEn", lesson.getEn());
            if (colTitle != null) {
                meta.put("collectionTitle", colTitle);
            }

            String title = lesson.getVi() != null && !lesson.getVi().isBlank() ? lesson.getVi() : lesson.getEn();

            result.put(lesson.getId(), CollectionItemResolvedData.builder()
                    .availability(CollectionItemAvailability.AVAILABLE)
                    .title(title)
                    .subtitle(lesson.getEn())
                    .slug(lesson.getSlug())
                    .route("/grammar/" + stt + "/" + lesson.getSlug())
                    .meta(meta)
                    .build());
        }

        return result;
    }

    private boolean isAccessible(GrammarLesson lesson, boolean isAdmin) {
        if (isAdmin) {
            return true;
        }
        return lesson.getCollection() != null && Boolean.TRUE.equals(lesson.getCollection().getIsPublished());
    }
}
