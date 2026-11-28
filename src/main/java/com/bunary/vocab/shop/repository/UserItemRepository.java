package com.bunary.vocab.shop.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.bunary.vocab.shop.model.UserItem;
import com.bunary.vocab.shop.model.enums.ShopCategory;

@Repository
public interface UserItemRepository extends JpaRepository<UserItem, Long> {

    @Query("SELECT ui FROM UserItem ui JOIN FETCH ui.shopItem WHERE ui.userId = :userId")
    List<UserItem> findAllByUserIdWithItem(@Param("userId") UUID userId);

    Optional<UserItem> findByUserIdAndShopItem_Id(UUID userId, UUID shopItemId);

    Optional<UserItem> findByUserIdAndShopItem_Code(UUID userId, String code);

    @Modifying
    @Query("UPDATE UserItem ui SET ui.equipped = false WHERE ui.userId = :userId AND ui.shopItem.category = :category AND ui.equipped = true")
    void unequipAllByCategory(@Param("userId") UUID userId, @Param("category") ShopCategory category);

    @Query("SELECT ui FROM UserItem ui JOIN FETCH ui.shopItem WHERE ui.userId = :userId AND ui.equipped = true")
    List<UserItem> findEquippedByUserId(@Param("userId") UUID userId);
}
