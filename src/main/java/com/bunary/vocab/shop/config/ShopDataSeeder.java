package com.bunary.vocab.shop.config;

import java.util.List;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import com.bunary.vocab.shop.model.ShopItem;
import com.bunary.vocab.shop.model.enums.CurrencyType;
import com.bunary.vocab.shop.model.enums.ItemRarity;
import com.bunary.vocab.shop.model.enums.ShopCategory;
import com.bunary.vocab.shop.repository.ShopItemRepository;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class ShopDataSeeder implements CommandLineRunner {

    private final ShopItemRepository shopItemRepo;

    @Override
    public void run(String... args) {
        if (shopItemRepo.count() > 0) {
            seedMissingDefaults();
            return;
        }

        List<ShopItem> defaults = List.of(
                item("deco-indigo", "Indigo Pulse", "Viền xanh chàm thanh lịch với nhịp sáng nhẹ quanh ảnh đại diện.",
                        ShopCategory.AVATAR_DECO, ItemRarity.RARE, CurrencyType.SPARK, 350, "decoIndigo", false),
                item("deco-sakura", "Sakura Ring", "Khung hoa anh đào hồng dịu nhẹ, hợp với giao diện sáng.",
                        ShopCategory.AVATAR_DECO, ItemRarity.RARE, CurrencyType.SPARK, 420, "decoSakura", false),
                item("deco-cyber", "Prism Orbit", "Vòng lăng kính chuyển sắc xoay mượt mà quanh avatar.",
                        ShopCategory.AVATAR_DECO, ItemRarity.EPIC, CurrencyType.CRYSTAL, 22, "decoPrism", false),
                item("deco-flame", "Streak Ember", "Biểu tượng ngọn lửa dành cho những người giữ chuỗi ngày học bền bỉ.",
                        ShopCategory.AVATAR_DECO, ItemRarity.LEGENDARY, CurrencyType.CRYSTAL, 35, "decoFlame", false),
                item("bn-slate", "Nordic Slate", "Nền xanh xám tối giản giúp nổi bật avatar và huy hiệu.",
                        ShopCategory.BANNER, ItemRarity.COMMON, CurrencyType.SPARK, 240, "bnSlate", false),
                item("bn-sunset", "Warm Dusk", "Sắc hoàng hôn ấm áp chuyển từ tím trầm sang cam nhạt.",
                        ShopCategory.BANNER, ItemRarity.RARE, CurrencyType.SPARK, 380, "bnSunset", false),
                item("bn-aurora", "Aurora Mist", "Dải cực quang chuyển động nhẹ nhàng trên phần đầu ProfileCard.",
                        ShopCategory.BANNER, ItemRarity.LEGENDARY, CurrencyType.CRYSTAL, 30, "bnAurora", false),
                item("fx-emerald", "Emerald Tint", "Phủ ánh xanh ngọc nhẹ từ đỉnh thẻ hồ sơ.",
                        ShopCategory.PROFILE_EFFECT, ItemRarity.RARE, CurrencyType.SPARK, 400, "fxEmerald", false),
                item("fx-stardust", "Twilight Wash", "Lớp phủ ánh chạng vạng dịu mắt bao quanh thẻ hồ sơ.",
                        ShopCategory.PROFILE_EFFECT, ItemRarity.EPIC, CurrencyType.CRYSTAL, 25, "fxTwilight", false),
                item("np-indigo", "Royal Blurple", "Tô điểm tên hiển thị bằng sắc xanh chàm đặc trưng.",
                        ShopCategory.NAMEPLATE, ItemRarity.RARE, CurrencyType.SPARK, 320, "npIndigo", false),
                item("np-amber", "Amber Gold", "Màu hổ phách ấm nổi bật trên nền thẻ sáng.",
                        ShopCategory.NAMEPLATE, ItemRarity.LEGENDARY, CurrencyType.CRYSTAL, 20, "npAmber", false),
                item("pwr-freeze", "Streak Freeze (x1)", "Tự động bảo vệ chuỗi ngày học nếu bạn lỡ quên ôn tập 1 ngày.",
                        ShopCategory.POWERUP, ItemRarity.COMMON, CurrencyType.SPARK, 200, "shield", true),
                item("pwr-xp", "Double XP (24h)", "Nhân đôi điểm XP nhận được trong vòng 24 giờ khi học từ vựng.",
                        ShopCategory.POWERUP, ItemRarity.RARE, CurrencyType.SPARK, 300, "zap", true),
                item("pwr-rank-shield", "Rank Shield (x1)",
                        "Tự động bảo vệ bậc giải đấu nếu bạn rơi vào khu vực giáng hạng cuối tuần.",
                        ShopCategory.POWERUP, ItemRarity.RARE, CurrencyType.SPARK, 300, "shield", true),
                item("food-grass", "Cỏ tươi xanh (x1)",
                        "Bữa ăn nhẹ cho Capybara, giúp hồi lại 16 giờ độ no (+2 tim).",
                        ShopCategory.PET_FOOD, ItemRarity.COMMON, CurrencyType.SPARK, 50, "grass", true),
                item("food-yuzu", "Quýt Yuzu (x1)",
                        "Món khoái khẩu của Capybara, giúp hồi lại 32 giờ độ no (+4 tim).",
                        ShopCategory.PET_FOOD, ItemRarity.RARE, CurrencyType.SPARK, 120, "yuzu", true),
                item("food-watermelon", "Dưa hấu mát lạnh (x1)",
                        "Bữa tiệc thịnh soạn giúp Capybara no căng bụng ngay lập tức (+6 tim).",
                        ShopCategory.PET_FOOD, ItemRarity.EPIC, CurrencyType.SPARK, 220, "watermelon", true)
        );

        shopItemRepo.saveAll(defaults);
    }

    private void seedMissingDefaults() {
        List<ShopItem> additions = List.of(
                item("pwr-rank-shield", "Rank Shield (x1)",
                        "Tự động bảo vệ bậc giải đấu nếu bạn rơi vào khu vực giáng hạng cuối tuần.",
                        ShopCategory.POWERUP, ItemRarity.RARE, CurrencyType.SPARK, 300, "shield", true),
                item("food-grass", "Cỏ tươi xanh (x1)",
                        "Bữa ăn nhẹ cho Capybara, giúp hồi lại 16 giờ độ no (+2 tim).",
                        ShopCategory.PET_FOOD, ItemRarity.COMMON, CurrencyType.SPARK, 50, "grass", true),
                item("food-yuzu", "Quýt Yuzu (x1)",
                        "Món khoái khẩu của Capybara, giúp hồi lại 32 giờ độ no (+4 tim).",
                        ShopCategory.PET_FOOD, ItemRarity.RARE, CurrencyType.SPARK, 120, "yuzu", true),
                item("food-watermelon", "Dưa hấu mát lạnh (x1)",
                        "Bữa tiệc thịnh soạn giúp Capybara no căng bụng ngay lập tức (+6 tim).",
                        ShopCategory.PET_FOOD, ItemRarity.EPIC, CurrencyType.SPARK, 220, "watermelon", true)
        );
        for (ShopItem candidate : additions) {
            if (shopItemRepo.findByCode(candidate.getCode()).isEmpty()) {
                shopItemRepo.save(candidate);
            }
        }
    }

    private ShopItem item(String code, String name, String desc, ShopCategory category,
            ItemRarity rarity, CurrencyType currency, long price, String assetKey, boolean consumable) {
        return ShopItem.builder()
                .code(code)
                .name(name)
                .description(desc)
                .category(category)
                .rarity(rarity)
                .currencyType(currency)
                .price(price)
                .assetKey(assetKey)
                .consumable(consumable)
                .active(true)
                .build();
    }
}
