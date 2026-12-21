package com.bunary.vocab.collection.dto.request;

import com.bunary.vocab.collection.model.enums.CollectionItemType;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CollectionItemReqDTO {

    @NotNull(message = "itemType is required")
    private CollectionItemType itemType;

    @NotNull(message = "itemId is required")
    private Long itemId;
}
