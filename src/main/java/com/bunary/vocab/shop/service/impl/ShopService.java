package com.bunary.vocab.shop.service.impl;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.bunary.vocab.code.ErrorCode;
import com.bunary.vocab.exception.ApiException;
import com.bunary.vocab.user.model.User;
import com.bunary.vocab.user.repository.UserRepository;
import com.bunary.vocab.security.SecurityUtil;
import com.bunary.vocab.shop.dto.response.ShopOverviewResDTO;
import com.bunary.vocab.shop.dto.response.ShopOverviewResDTO.ShopItemResDTO;
import com.bunary.vocab.shop.model.ShopItem;
import com.bunary.vocab.shop.model.UserItem;
import com.bunary.vocab.shop.model.enums.CurrencyType;
import com.bunary.vocab.shop.model.enums.ShopCategory;
import com.bunary.vocab.shop.repository.ShopItemRepository;
import com.bunary.vocab.shop.repository.UserItemRepository;
import com.bunary.vocab.shop.service.IShopService;
import com.bunary.vocab.user.model.UserStats;
import com.bunary.vocab.user.repository.UserStatsRepo;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ShopService implements IShopService {

    private final SecurityUtil securityUtil;
    private final ShopItemRepository shopItemRepo;
    private final UserItemRepository userItemRepo;
    private final UserStatsRepo userStatsRepo;
    private final UserRepository userRepo;

    @Override
    @Transactional(readOnly = true)
    public ShopOverviewResDTO getShopOverview() {
        UUID userId = securityUtil.getCurrentUserId();
        return buildOverview(userId);
    }

    @Override
    @Transactional
    public ShopOverviewResDTO buyItem(UUID itemId) {
        UUID userId = securityUtil.getCurrentUserId();
        ShopItem item = findActiveItem(itemId);

        UserItem existing = userItemRepo.findByUserIdAndShopItem_Id(userId, itemId).orElse(null);
        if (existing != null && !item.isConsumable()) {
            throw new ApiException(ErrorCode.INVALID_REQUEST, "Bạn đã sở hữu vật phẩm này rồi");
        }

        deductCurrency(userId, item.getCurrencyType(), item.getPrice());

        if (existing != null) {
            existing.setQuantity(existing.getQuantity() + 1);
            userItemRepo.save(existing);
        } else {
            if (!item.isConsumable()) {
                userItemRepo.unequipAllByCategory(userId, item.getCategory());
            }
            userItemRepo.save(UserItem.builder()
                    .userId(userId)
                    .shopItem(item)
                    .quantity(1)
                    .equipped(!item.isConsumable())
                    .build());
        }

        return buildOverview(userId);
    }

    @Override
    @Transactional
    public ShopOverviewResDTO toggleEquip(UUID itemId) {
        UUID userId = securityUtil.getCurrentUserId();
        UserItem userItem = userItemRepo.findByUserIdAndShopItem_Id(userId, itemId)
                .orElseThrow(() -> new ApiException(ErrorCode.INVALID_REQUEST, "Bạn chưa sở hữu vật phẩm này"));

        ShopItem item = userItem.getShopItem();
        if (item.isConsumable()) {
            throw new ApiException(ErrorCode.INVALID_REQUEST, "Vật phẩm tiêu hao không thể trang bị");
        }

        boolean nextEquipped = !userItem.isEquipped();
        if (nextEquipped) {
            userItemRepo.unequipAllByCategory(userId, item.getCategory());
        }
        userItem.setEquipped(nextEquipped);
        userItemRepo.save(userItem);

        return buildOverview(userId);
    }

    @Override
    @Transactional
    public ShopOverviewResDTO usePowerup(UUID itemId) {
        UUID userId = securityUtil.getCurrentUserId();
        UserItem userItem = userItemRepo.findByUserIdAndShopItem_Id(userId, itemId)
                .orElseThrow(() -> new ApiException(ErrorCode.INVALID_REQUEST, "Bạn chưa sở hữu vật phẩm này"));

        if (userItem.getShopItem().getCategory() == ShopCategory.PET_FOOD) {
            throw new ApiException(ErrorCode.INVALID_REQUEST,
                    "Hãy dùng thức ăn này để cho thú cưng ăn trong Hồ sơ của bạn");
        }
        if (!userItem.getShopItem().isConsumable()) {
            throw new ApiException(ErrorCode.INVALID_REQUEST, "Vật phẩm này không phải vật phẩm tiêu hao");
        }
        if (userItem.getQuantity() <= 0) {
            throw new ApiException(ErrorCode.INVALID_REQUEST, "Bạn đã hết vật phẩm này");
        }

        int remaining = userItem.getQuantity() - 1;
        if (remaining == 0) {
            userItemRepo.delete(userItem);
        } else {
            userItem.setQuantity(remaining);
            userItemRepo.save(userItem);
        }

        return buildOverview(userId);
    }

    private ShopItem findActiveItem(UUID itemId) {
        ShopItem item = shopItemRepo.findById(itemId)
                .orElseThrow(() -> new ApiException(ErrorCode.INVALID_REQUEST, "Vật phẩm không tồn tại"));
        if (!item.isActive()) {
            throw new ApiException(ErrorCode.INVALID_REQUEST, "Vật phẩm hiện không còn bán");
        }
        return item;
    }

    private void deductCurrency(UUID userId, CurrencyType currencyType, long price) {
        if (currencyType == CurrencyType.SPARK) {
            UserStats stats = userStatsRepo.findFirstByUserId(userId)
                    .orElseThrow(() -> new ApiException(ErrorCode.INVALID_REQUEST, "Không đủ Spark để mua vật phẩm"));
            if (stats.getSpark() < price) {
                throw new ApiException(ErrorCode.INVALID_REQUEST, "Bạn không đủ Spark để mua vật phẩm này");
            }
            stats.setSpark((int) (stats.getSpark() - price));
            userStatsRepo.save(stats);
            return;
        }

        User user = userRepo.findById(userId)
                .orElseThrow(() -> new ApiException(ErrorCode.INVALID_REQUEST, "Không tìm thấy người dùng"));
        long currentCrystal = user.getCrystalBalance() != null ? user.getCrystalBalance() : 0L;
        if (currentCrystal < price) {
            throw new ApiException(ErrorCode.INSUFFICIENT_CRYSTAL, "Bạn không đủ Crystal để mua vật phẩm này");
        }
        user.setCrystalBalance(currentCrystal - price);
        userRepo.save(user);
    }

    private ShopOverviewResDTO buildOverview(UUID userId) {
        List<ShopItem> catalog = shopItemRepo.findByActiveTrueOrderByCategoryAscPriceAsc();
        Map<UUID, UserItem> ownedMap = userItemRepo.findAllByUserIdWithItem(userId).stream()
                .collect(Collectors.toMap(ui -> ui.getShopItem().getId(), Function.identity()));

        Map<ShopCategory, UUID> equippedByCategory = new EnumMap<>(ShopCategory.class);
        List<ShopItemResDTO> itemDTOs = catalog.stream().map(item -> {
            UserItem owned = ownedMap.get(item.getId());
            boolean isOwned = owned != null && owned.getQuantity() > 0;
            boolean isEquipped = isOwned && owned.isEquipped();
            if (isEquipped) {
                equippedByCategory.put(item.getCategory(), item.getId());
            }
            return ShopItemResDTO.builder()
                    .id(item.getId())
                    .code(item.getCode())
                    .name(item.getName())
                    .description(item.getDescription())
                    .category(item.getCategory())
                    .rarity(item.getRarity())
                    .currencyType(item.getCurrencyType())
                    .price(item.getPrice())
                    .assetKey(item.getAssetKey())
                    .consumable(item.isConsumable())
                    .owned(isOwned)
                    .equipped(isEquipped)
                    .quantity(owned != null ? owned.getQuantity() : 0)
                    .build();
        }).toList();

        int sparkBalance = userStatsRepo.findFirstByUserId(userId)
                .map(UserStats::getSpark)
                .orElse(0);
        long crystalBalance = userRepo.findById(userId)
                .map(u -> u.getCrystalBalance() != null ? u.getCrystalBalance() : 0L)
                .orElse(0L);

        return ShopOverviewResDTO.builder()
                .sparkBalance(sparkBalance)
                .crystalBalance(crystalBalance)
                .items(itemDTOs)
                .equippedByCategory(equippedByCategory)
                .build();
    }
}
