package com.bunary.vocab.wordset.resolver;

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
import com.bunary.vocab.wordset.model.WordSetTopic;
import com.bunary.vocab.wordset.repository.WordSetTopicRepository;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class WordSetTopicCollectionResolver implements CollectionItemResolver {

    private final WordSetTopicRepository wordSetTopicRepository;

    @Override
    public CollectionItemType getType() {
        return CollectionItemType.WORDSET_TOPIC;
    }

    @Override
    public String resolveSnapshotTitleAndValidate(Long itemId, UUID currentUserId, boolean isAdmin) {
        WordSetTopic topic = wordSetTopicRepository.findById(itemId)
                .orElseThrow(() -> new ApiException(ErrorCode.ID_NOT_FOUND));

        if (!isAccessible(topic, currentUserId, isAdmin)) {
            throw new ApiException(ErrorCode.FORBIDDEN);
        }

        return topic.getTitle();
    }

    @Override
    public Map<Long, CollectionItemResolvedData> resolveBatch(List<Long> itemIds, UUID viewerUserId, boolean isAdmin) {
        Map<Long, CollectionItemResolvedData> result = new HashMap<>();
        if (itemIds == null || itemIds.isEmpty()) {
            return result;
        }

        List<WordSetTopic> topics = wordSetTopicRepository.findAllById(itemIds);
        for (WordSetTopic topic : topics) {
            if (!isAccessible(topic, viewerUserId, isAdmin)) {
                result.put(topic.getId(), CollectionItemResolvedData.builder()
                        .availability(CollectionItemAvailability.PRIVATE)
                        .build());
                continue;
            }

            Map<String, Object> meta = new HashMap<>();
            meta.put("visibility", topic.getVisibility());

            result.put(topic.getId(), CollectionItemResolvedData.builder()
                    .availability(CollectionItemAvailability.AVAILABLE)
                    .title(topic.getTitle())
                    .subtitle(topic.getDescription())
                    .route("/wordsets/topics/" + topic.getId())
                    .meta(meta)
                    .build());
        }

        return result;
    }

    private boolean isAccessible(WordSetTopic topic, UUID viewerUserId, boolean isAdmin) {
        if (isAdmin) {
            return true;
        }
        String vis = topic.getVisibility();
        if ("PUBLIC".equalsIgnoreCase(vis) || "SYSTEM".equalsIgnoreCase(vis)) {
            return true;
        }
        return viewerUserId != null && viewerUserId.equals(topic.getOwnerId());
    }
}
