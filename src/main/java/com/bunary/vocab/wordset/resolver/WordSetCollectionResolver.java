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
import com.bunary.vocab.wordset.model.WordSet;
import com.bunary.vocab.wordset.model.enums.VisibilityEnum;
import com.bunary.vocab.wordset.repository.WordSetRepository;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class WordSetCollectionResolver implements CollectionItemResolver {

    private final WordSetRepository wordSetRepository;

    @Override
    public CollectionItemType getType() {
        return CollectionItemType.WORDSET;
    }

    @Override
    public String resolveSnapshotTitleAndValidate(Long itemId, UUID currentUserId, boolean isAdmin) {
        WordSet ws = wordSetRepository.findById(itemId)
                .orElseThrow(() -> new ApiException(ErrorCode.ID_NOT_FOUND));

        if (ws.getDeletedAt() != null) {
            throw new ApiException(ErrorCode.ID_NOT_FOUND);
        }

        if (!isAccessible(ws, currentUserId, isAdmin)) {
            throw new ApiException(ErrorCode.FORBIDDEN);
        }

        return ws.getTitle();
    }

    @Override
    public Map<Long, CollectionItemResolvedData> resolveBatch(List<Long> itemIds, UUID viewerUserId, boolean isAdmin) {
        Map<Long, CollectionItemResolvedData> result = new HashMap<>();
        if (itemIds == null || itemIds.isEmpty()) {
            return result;
        }

        List<WordSet> wordSets = wordSetRepository.findAllWithUserByIdIn(itemIds);
        for (WordSet ws : wordSets) {
            if (ws.getDeletedAt() != null) {
                continue;
            }

            if (!isAccessible(ws, viewerUserId, isAdmin)) {
                result.put(ws.getId(), CollectionItemResolvedData.builder()
                        .availability(CollectionItemAvailability.PRIVATE)
                        .build());
                continue;
            }

            Map<String, Object> meta = new HashMap<>();
            if (ws.getLevel() != null) {
                meta.put("level", ws.getLevel().name());
            }
            if (ws.getUser() != null) {
                meta.put("authorName", ws.getUser().getFullName() != null ? ws.getUser().getFullName() : ws.getUser().getUsername());
            }

            result.put(ws.getId(), CollectionItemResolvedData.builder()
                    .availability(CollectionItemAvailability.AVAILABLE)
                    .title(ws.getTitle())
                    .subtitle(ws.getDescription())
                    .thumbnailUrl(ws.getThumbnail())
                    .route("/wordset/" + ws.getId())
                    .meta(meta)
                    .build());
        }

        return result;
    }

    private boolean isAccessible(WordSet ws, UUID viewerUserId, boolean isAdmin) {
        if (isAdmin) {
            return true;
        }
        if (Boolean.TRUE.equals(ws.getIsSystem()) || ws.getVisibility() == VisibilityEnum.PUBLIC) {
            return true;
        }
        UUID ownerId = ws.getUser() != null ? ws.getUser().getId() : null;
        return viewerUserId != null && viewerUserId.equals(ownerId);
    }
}
