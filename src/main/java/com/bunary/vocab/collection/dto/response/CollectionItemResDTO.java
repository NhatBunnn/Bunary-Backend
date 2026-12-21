package com.bunary.vocab.collection.dto.response;

import java.time.Instant;
import java.util.Map;

import com.bunary.vocab.collection.model.enums.CollectionItemAvailability;
import com.bunary.vocab.collection.model.enums.CollectionItemType;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CollectionItemResDTO {
    private Long id;
    private CollectionItemType itemType;
    private Long itemId;
    private Integer sortOrder;
    private Instant addedAt;
    private CollectionItemAvailability availability;
    private String title;
    private String subtitle;
    private String thumbnailUrl;
    private String slug;
    private String route;
    private Map<String, Object> meta;
}
