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
import com.bunary.vocab.typing.model.TypingTopic;
import com.bunary.vocab.typing.repository.TypingTopicRepository;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class TypingTopicCollectionResolver implements CollectionItemResolver {

    private final TypingTopicRepository typingTopicRepository;

    @Override
    public CollectionItemType getType() {
        return CollectionItemType.TYPING_TOPIC;
    }

    @Override
    public String resolveSnapshotTitleAndValidate(Long itemId, UUID currentUserId, boolean isAdmin) {
        TypingTopic topic = typingTopicRepository.findById(itemId)
                .orElseThrow(() -> new ApiException(ErrorCode.ID_NOT_FOUND));

        if (!isAccessible(topic, currentUserId, isAdmin)) {
            throw new ApiException(ErrorCode.FORBIDDEN);
        }

        return topic.getTitleVi() != null && !topic.getTitleVi().isBlank()
                ? topic.getTitleVi()
                : topic.getTitle();
    }

    @Override
    public Map<Long, CollectionItemResolvedData> resolveBatch(List<Long> itemIds, UUID viewerUserId, boolean isAdmin) {
        Map<Long, CollectionItemResolvedData> result = new HashMap<>();
        if (itemIds == null || itemIds.isEmpty()) {
            return result;
        }

        List<TypingTopic> topics = typingTopicRepository.findAllById(itemIds);
        for (TypingTopic topic : topics) {
            if (!isAccessible(topic, viewerUserId, isAdmin)) {
                result.put(topic.getId(), CollectionItemResolvedData.builder()
                        .availability(CollectionItemAvailability.PRIVATE)
                        .build());
                continue;
            }

            Map<String, Object> meta = new HashMap<>();
            meta.put("titleEn", topic.getTitle());
            meta.put("iconKey", topic.getIconKey());

            String title = topic.getTitleVi() != null && !topic.getTitleVi().isBlank()
                    ? topic.getTitleVi()
                    : topic.getTitle();

            result.put(topic.getId(), CollectionItemResolvedData.builder()
                    .availability(CollectionItemAvailability.AVAILABLE)
                    .title(title)
                    .subtitle(topic.getDescription())
                    .slug(topic.getSlug())
                    .route("/sentence-typing/" + topic.getSlug())
                    .meta(meta)
                    .build());
        }

        return result;
    }

    private boolean isAccessible(TypingTopic topic, UUID viewerUserId, boolean isAdmin) {
        if (isAdmin) {
            return true;
        }
        if (viewerUserId != null && viewerUserId.equals(topic.getOwnerId())) {
            return true;
        }
        if (!Boolean.TRUE.equals(topic.getIsPublished())) {
            return false;
        }
        String vis = topic.getVisibility();
        return "PUBLIC".equalsIgnoreCase(vis) || "SYSTEM".equalsIgnoreCase(vis);
    }
}
