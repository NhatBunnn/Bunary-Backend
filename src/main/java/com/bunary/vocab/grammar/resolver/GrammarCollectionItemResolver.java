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
import com.bunary.vocab.grammar.model.GrammarCollection;
import com.bunary.vocab.grammar.repository.GrammarCollectionRepository;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class GrammarCollectionItemResolver implements CollectionItemResolver {

    private final GrammarCollectionRepository grammarCollectionRepository;

    @Override
    public CollectionItemType getType() {
        return CollectionItemType.GRAMMAR_COLLECTION;
    }

    @Override
    public String resolveSnapshotTitleAndValidate(Long itemId, UUID currentUserId, boolean isAdmin) {
        GrammarCollection gc = grammarCollectionRepository.findById(itemId)
                .orElseThrow(() -> new ApiException(ErrorCode.ID_NOT_FOUND));

        if (!isAccessible(gc, isAdmin)) {
            throw new ApiException(ErrorCode.FORBIDDEN);
        }

        return gc.getVi() != null && !gc.getVi().isBlank() ? gc.getVi() : gc.getEn();
    }

    @Override
    public Map<Long, CollectionItemResolvedData> resolveBatch(List<Long> itemIds, UUID viewerUserId, boolean isAdmin) {
        Map<Long, CollectionItemResolvedData> result = new HashMap<>();
        if (itemIds == null || itemIds.isEmpty()) {
            return result;
        }

        List<GrammarCollection> collections = grammarCollectionRepository.findAllById(itemIds);
        for (GrammarCollection gc : collections) {
            if (!isAccessible(gc, isAdmin)) {
                result.put(gc.getId(), CollectionItemResolvedData.builder()
                        .availability(CollectionItemAvailability.PRIVATE)
                        .build());
                continue;
            }

            Map<String, Object> meta = new HashMap<>();
            meta.put("stt", gc.getStt());
            meta.put("stageCode", gc.getStageCode());
            meta.put("titleEn", gc.getEn());

            String title = gc.getVi() != null && !gc.getVi().isBlank() ? gc.getVi() : gc.getEn();

            result.put(gc.getId(), CollectionItemResolvedData.builder()
                    .availability(CollectionItemAvailability.AVAILABLE)
                    .title(title)
                    .subtitle(gc.getEn())
                    .slug(gc.getStt())
                    .route("/grammar/" + gc.getStt())
                    .meta(meta)
                    .build());
        }

        return result;
    }

    private boolean isAccessible(GrammarCollection gc, boolean isAdmin) {
        return isAdmin || Boolean.TRUE.equals(gc.getIsPublished());
    }
}
