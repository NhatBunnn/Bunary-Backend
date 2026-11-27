package com.bunary.vocab.shop.dto.response;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.bunary.vocab.shop.model.enums.CurrencyType;
import com.bunary.vocab.shop.model.enums.ItemRarity;
import com.bunary.vocab.shop.model.enums.ShopCategory;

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
public class ShopOverviewResDTO {

    private int sparkBalance;
    private long crystalBalance;
    private List<ShopItemResDTO> items;
    private Map<ShopCategory, UUID> equippedByCategory;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class ShopItemResDTO {
        private UUID id;
        private String code;
        private String name;
        private String description;
        private ShopCategory category;
        private ItemRarity rarity;
        private CurrencyType currencyType;
        private long price;
        private String assetKey;
        private boolean consumable;
        private boolean owned;
        private boolean equipped;
        private int quantity;
    }
}
