package com.bunary.vocab.collection.resolver;

import java.util.Map;

import com.bunary.vocab.collection.model.enums.CollectionItemAvailability;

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
public class CollectionItemResolvedData {
    private CollectionItemAvailability availability;
    private String title;
    private String subtitle;
    private String thumbnailUrl;
    private String slug;
    private String route;
    private Map<String, Object> meta;
}
