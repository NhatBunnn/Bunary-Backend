package com.bunary.vocab.collection.resolver;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.bunary.vocab.collection.model.enums.CollectionItemType;

public interface CollectionItemResolver {

    CollectionItemType getType();

    /**
     * Validates that the item exists and is accessible by the current user,
     * returning the title to snapshot when adding to a collection.
     */
    String resolveSnapshotTitleAndValidate(Long itemId, UUID currentUserId, boolean isAdmin);

    /**
     * Batch-resolves items by IDs for display in a collection, enforcing privacy rules.
     * Missing IDs should be omitted from the returned map (treated as DELETED by caller).
     */
    Map<Long, CollectionItemResolvedData> resolveBatch(List<Long> itemIds, UUID viewerUserId, boolean isAdmin);
}
