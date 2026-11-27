package com.bunary.vocab.shop.model;

import java.util.UUID;

import com.bunary.vocab.shop.model.enums.CurrencyType;
import com.bunary.vocab.shop.model.enums.ItemRarity;
import com.bunary.vocab.shop.model.enums.ShopCategory;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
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
@Entity
@Table(name = "shop_items")
public class ShopItem {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, unique = true, length = 64)
    private String code;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(nullable = false, length = 500)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private ShopCategory category;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private ItemRarity rarity;

    @Enumerated(EnumType.STRING)
    @Column(name = "currency_type", nullable = false, length = 16)
    private CurrencyType currencyType;

    @Column(nullable = false)
    private long price;

    @Column(name = "asset_key", length = 120)
    private String assetKey;

    @Column(nullable = false)
    @Builder.Default
    private boolean consumable = false;

    @Column(nullable = false)
    @Builder.Default
    private boolean active = true;
}
