package com.bunary.vocab.pet.service.impl;

import java.time.Duration;
import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.bunary.vocab.code.ErrorCode;
import com.bunary.vocab.exception.ApiException;
import com.bunary.vocab.pet.dto.response.PetStatusResDTO;
import com.bunary.vocab.pet.dto.response.PetStatusResDTO.PetFoodInventoryDTO;
import com.bunary.vocab.pet.model.PetState;
import com.bunary.vocab.pet.model.UserPet;
import com.bunary.vocab.pet.repository.UserPetRepository;
import com.bunary.vocab.pet.service.IPetService;
import com.bunary.vocab.security.SecurityUtil;
import com.bunary.vocab.shop.model.ShopItem;
import com.bunary.vocab.shop.model.UserItem;
import com.bunary.vocab.shop.model.enums.ShopCategory;
import com.bunary.vocab.shop.repository.UserItemRepository;
import com.bunary.vocab.user.repository.UserRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class PetService implements IPetService {

    private static final double HIBERNATE_HOURS = 48.0;

    private record FoodEffect(int restoreHours, int bonusHearts) {
    }

    private static final Map<String, FoodEffect> FOOD_EFFECTS = Map.of(
            "food-grass", new FoodEffect(16, 2),
            "food-yuzu", new FoodEffect(32, 4),
            "food-watermelon", new FoodEffect(48, 6)
    );

    private final SecurityUtil securityUtil;
    private final UserPetRepository userPetRepo;
    private final UserItemRepository userItemRepo;
    private final UserRepository userRepo;

    @Override
    @Transactional
    public PetStatusResDTO getPetStatus(UUID targetUserId) {
        UserPet pet = getOrCreatePet(targetUserId);
        UUID viewerId = getCurrentUserIdOrNull();
        boolean isOwner = viewerId != null && viewerId.equals(targetUserId);
        return toDto(pet, isOwner);
    }

    @Override
    @Transactional
    public PetStatusResDTO getMyPetStatus() {
        UUID currentUserId = securityUtil.getCurrentUserId();
        UserPet pet = getOrCreatePet(currentUserId);
        return toDto(pet, true);
    }

    @Override
    @Transactional
    public PetStatusResDTO feedPet(UUID itemId) {
        UUID currentUserId = securityUtil.getCurrentUserId();
        UserPet pet = getOrCreatePet(currentUserId);

        UserItem userItem = userItemRepo.findByUserIdAndShopItem_Id(currentUserId, itemId)
                .orElseThrow(() -> new ApiException(ErrorCode.INVALID_REQUEST, "Bạn chưa sở hữu thức ăn này"));

        ShopItem shopItem = userItem.getShopItem();
        if (shopItem.getCategory() != ShopCategory.PET_FOOD) {
            throw new ApiException(ErrorCode.INVALID_REQUEST, "Vật phẩm này không phải thức ăn cho thú cưng");
        }
        if (userItem.getQuantity() <= 0) {
            throw new ApiException(ErrorCode.INVALID_REQUEST, "Bạn đã hết thức ăn này");
        }

        int remaining = userItem.getQuantity() - 1;
        if (remaining == 0) {
            userItemRepo.delete(userItem);
        } else {
            userItem.setQuantity(remaining);
            userItemRepo.save(userItem);
        }

        FoodEffect effect = FOOD_EFFECTS.getOrDefault(shopItem.getCode(), new FoodEffect(24, 3));
        Instant now = Instant.now();
        double currentHours = Math.min(HIBERNATE_HOURS, computeHoursSinceFed(pet.getLastFedAt(), now));
        double newHoursAgo = Math.max(0.0, currentHours - effect.restoreHours());
        Instant newLastFedAt = now.minusMillis((long) (newHoursAgo * 3600_000L));

        pet.setLastFedAt(newLastFedAt);
        pet.setHearts(pet.getHearts() + effect.bonusHearts());
        userPetRepo.save(pet);

        return toDto(pet, true);
    }

    @Override
    @Transactional
    public PetStatusResDTO petCompanion(UUID targetUserId) {
        UserPet pet = getOrCreatePet(targetUserId);
        double hours = computeHoursSinceFed(pet.getLastFedAt(), Instant.now());
        if (resolveState(hours) == PetState.HIBERNATING) {
            throw new ApiException(ErrorCode.INVALID_REQUEST,
                    "Capybara đang ngủ đông, cần cho ăn để đánh thức!");
        }

        pet.setHearts(pet.getHearts() + 1);
        userPetRepo.save(pet);

        UUID viewerId = getCurrentUserIdOrNull();
        boolean isOwner = viewerId != null && viewerId.equals(targetUserId);
        return toDto(pet, isOwner);
    }

    private UserPet getOrCreatePet(UUID userId) {
        return userPetRepo.findByUserId(userId).orElseGet(() -> {
            if (!userRepo.existsById(userId)) {
                throw new ApiException(ErrorCode.USER_NOT_FOUND, "Không tìm thấy người dùng");
            }
            return userPetRepo.save(UserPet.builder()
                    .userId(userId)
                    .characterKey("capybara")
                    .backgroundKey("house-room")
                    .name("Mochi")
                    .hearts(0L)
                    .lastFedAt(Instant.now())
                    .build());
        });
    }

    private PetStatusResDTO toDto(UserPet pet, boolean isOwner) {
        double hours = computeHoursSinceFed(pet.getLastFedAt(), Instant.now());
        PetState state = resolveState(hours);

        List<PetFoodInventoryDTO> foods = isOwner
                ? userItemRepo.findAllByUserIdWithItem(pet.getUserId()).stream()
                        .filter(ui -> ui.getShopItem().getCategory() == ShopCategory.PET_FOOD && ui.getQuantity() > 0)
                        .map(ui -> {
                            ShopItem si = ui.getShopItem();
                            FoodEffect effect = FOOD_EFFECTS.getOrDefault(si.getCode(), new FoodEffect(24, 3));
                            return PetFoodInventoryDTO.builder()
                                    .itemId(si.getId())
                                    .code(si.getCode())
                                    .name(si.getName())
                                    .assetKey(si.getAssetKey())
                                    .quantity(ui.getQuantity())
                                    .restoreHours(effect.restoreHours())
                                    .bonusHearts(effect.bonusHearts())
                                    .build();
                        })
                        .toList()
                : Collections.emptyList();

        return PetStatusResDTO.builder()
                .userId(pet.getUserId())
                .characterKey(pet.getCharacterKey())
                .backgroundKey(pet.getBackgroundKey())
                .name(pet.getName())
                .hearts(pet.getHearts())
                .state(state)
                .stateLabel(state.getLabel())
                .hoursSinceFed(Math.round(hours * 10.0) / 10.0)
                .lastFedAt(pet.getLastFedAt())
                .owner(isOwner)
                .foods(foods)
                .build();
    }

    private double computeHoursSinceFed(Instant lastFedAt, Instant now) {
        if (lastFedAt == null) {
            return 0.0;
        }
        long millis = Math.max(0L, Duration.between(lastFedAt, now).toMillis());
        return millis / 3600_000.0;
    }

    private PetState resolveState(double hoursSinceFed) {
        if (hoursSinceFed <= 12.0) {
            return PetState.FULL;
        }
        if (hoursSinceFed <= 24.0) {
            return PetState.NORMAL;
        }
        if (hoursSinceFed <= 36.0) {
            return PetState.PECKISH;
        }
        if (hoursSinceFed <= HIBERNATE_HOURS) {
            return PetState.HUNGRY;
        }
        return PetState.HIBERNATING;
    }

    private UUID getCurrentUserIdOrNull() {
        try {
            return securityUtil.getCurrentUser()
                    .filter(s -> !"anonymousUser".equals(s))
                    .map(UUID::fromString)
                    .orElse(null);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
