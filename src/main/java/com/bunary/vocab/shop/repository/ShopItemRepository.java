package com.bunary.vocab.shop.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.bunary.vocab.shop.model.ShopItem;

@Repository
public interface ShopItemRepository extends JpaRepository<ShopItem, UUID> {
    List<ShopItem> findByActiveTrueOrderByCategoryAscPriceAsc();

    Optional<ShopItem> findByCode(String code);
}
