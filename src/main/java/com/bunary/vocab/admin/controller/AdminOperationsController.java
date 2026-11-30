package com.bunary.vocab.admin.controller;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.bunary.vocab.common.dto.SuccessReponseDTO;
import com.bunary.vocab.learning.repository.LearningSessionRepository;
import com.bunary.vocab.wordset.model.WordSet;
import com.bunary.vocab.wordset.model.enums.ModerationStatusEnum;
import com.bunary.vocab.payment.model.CrystalPackage;
import com.bunary.vocab.payment.model.PaymentOrder;
import com.bunary.vocab.payment.model.enums.PaymentStatus;
import com.bunary.vocab.payment.repository.CrystalPackageRepository;
import com.bunary.vocab.payment.repository.PaymentOrderRepository;
import com.bunary.vocab.user.repository.UserRepository;
import com.bunary.vocab.word.repository.WordRepository;
import com.bunary.vocab.wordset.repository.WordSetRepository;
import com.bunary.vocab.security.PermissionConstants;
import com.bunary.vocab.shop.model.ShopItem;
import com.bunary.vocab.shop.model.enums.CurrencyType;
import com.bunary.vocab.shop.model.enums.ItemRarity;
import com.bunary.vocab.shop.model.enums.ShopCategory;
import com.bunary.vocab.shop.repository.ShopItemRepository;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/admin")
@RequiredArgsConstructor
public class AdminOperationsController {

    private final UserRepository userRepository;
    private final WordSetRepository wordSetRepository;
    private final WordRepository wordRepository;
    private final LearningSessionRepository learningSessionRepository;
    private final ShopItemRepository shopItemRepository;
    private final CrystalPackageRepository crystalPackageRepository;
    private final PaymentOrderRepository paymentOrderRepository;

    @GetMapping("/overview")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('" + PermissionConstants.OVERVIEW_VIEW + "')")
    @Transactional(readOnly = true)
    public ResponseEntity<?> getOverview() {
        long totalUsers = userRepository.count();
        long totalWordSets = wordSetRepository.count();
        long totalWords = wordRepository.count();
        long totalSessions = learningSessionRepository.count();

        List<PaymentOrder> allOrders = paymentOrderRepository.findAll(Sort.by(Sort.Direction.DESC, "id"));
        long totalRevenue = allOrders.stream()
                .filter(o -> o.getStatus() == PaymentStatus.SUCCESS)
                .mapToLong(PaymentOrder::getAmount)
                .sum();

        List<Map<String, Object>> recentWordSets = wordSetRepository
                .findAll(Sort.by(Sort.Direction.DESC, "id"))
                .stream()
                .limit(5)
                .map(ws -> {
                    Map<String, Object> m = new HashMap<>();
                    m.put("id", ws.getId());
                    m.put("title", ws.getTitle());
                    m.put("author", ws.getUser() != null ? ws.getUser().getFullName() : "Hệ thống");
                    m.put("wordsCount", ws.getWords() != null ? ws.getWords().size() : 0);
                    m.put("moderationStatus", ws.getModerationStatus() != null ? ws.getModerationStatus().name() : "APPROVED");
                    return m;
                })
                .toList();

        List<Map<String, Object>> recentUsers = userRepository
                .findAll(Sort.by(Sort.Direction.DESC, "createdAt"))
                .stream()
                .limit(5)
                .map(u -> {
                    Map<String, Object> m = new HashMap<>();
                    m.put("id", u.getId());
                    m.put("fullName", u.getFullName());
                    m.put("email", u.getEmail());
                    m.put("createdAt", u.getCreatedAt());
                    return m;
                })
                .toList();

        Map<String, Object> data = new HashMap<>();
        data.put("totalUsers", totalUsers);
        data.put("totalWordSets", totalWordSets);
        data.put("totalWords", totalWords);
        data.put("totalSessions", totalSessions);
        data.put("totalRevenue", totalRevenue);
        data.put("recentWordSets", recentWordSets);
        data.put("recentUsers", recentUsers);

        return ResponseEntity.ok(SuccessReponseDTO.builder()
                .timestamp(LocalDateTime.now())
                .statusCode(200)
                .message("Admin overview retrieved")
                .data(data)
                .build());
    }

    @GetMapping("/wordsets")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('" + PermissionConstants.WORDSET_MODERATE + "')")
    @Transactional(readOnly = true)
    public ResponseEntity<?> getAllWordSets() {
        List<Map<String, Object>> list = wordSetRepository
                .findAll(Sort.by(Sort.Direction.DESC, "id"))
                .stream()
                .filter(ws -> ws.getDeletedAt() == null)
                .map(ws -> {
                    Map<String, Object> m = new HashMap<>();
                    m.put("id", ws.getId());
                    m.put("title", ws.getTitle());
                    m.put("description", ws.getDescription());
                    m.put("thumbnail", ws.getThumbnail());
                    m.put("level", ws.getLevel() != null ? ws.getLevel().name() : null);
                    m.put("visibility", ws.getVisibility() != null ? ws.getVisibility().name() : "PRIVATE");
                    m.put("moderationStatus", ws.getModerationStatus() != null ? ws.getModerationStatus().name() : "APPROVED");
                    m.put("moderationReason", ws.getModerationReason());
                    m.put("wordCount", ws.getWords() != null ? ws.getWords().size() : 0);
                    m.put("creatorName", ws.getUser() != null ? ws.getUser().getFullName() : "Hệ thống");
                    m.put("createdAt", ws.getCreatedAt());
                    return m;
                })
                .toList();

        return ResponseEntity.ok(SuccessReponseDTO.builder()
                .timestamp(LocalDateTime.now())
                .statusCode(200)
                .message("WordSets retrieved")
                .data(list)
                .build());
    }

    @PatchMapping("/wordsets/{id}/moderation")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('" + PermissionConstants.WORDSET_MODERATE + "')")
    @Transactional
    public ResponseEntity<?> moderateWordSet(@PathVariable Long id, @RequestBody Map<String, String> body) {
        WordSet ws = wordSetRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("WordSet not found"));
        String statusStr = body.getOrDefault("status", "APPROVED");
        ws.setModerationStatus(ModerationStatusEnum.valueOf(statusStr));
        ws.setModerationReason(body.get("reason"));
        wordSetRepository.save(ws);

        return ResponseEntity.ok(SuccessReponseDTO.builder()
                .timestamp(LocalDateTime.now())
                .statusCode(200)
                .message("WordSet moderation updated")
                .data(Map.of("id", ws.getId(), "moderationStatus", ws.getModerationStatus().name()))
                .build());
    }

    @DeleteMapping("/wordsets/{id}")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('" + PermissionConstants.WORDSET_DELETE_ANY + "')")
    @Transactional
    public ResponseEntity<?> deleteWordSet(@PathVariable Long id) {
        WordSet ws = wordSetRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("WordSet not found"));
        ws.setDeletedAt(java.time.Instant.now());
        wordSetRepository.save(ws);
        return ResponseEntity.ok(SuccessReponseDTO.builder()
                .timestamp(LocalDateTime.now())
                .statusCode(200)
                .message("WordSet deleted")
                .build());
    }

    @GetMapping("/shop-items")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('" + PermissionConstants.SHOP_MANAGE + "')")
    public ResponseEntity<?> getShopItems() {
        List<ShopItem> items = shopItemRepository.findAll();
        return ResponseEntity.ok(SuccessReponseDTO.builder()
                .timestamp(LocalDateTime.now())
                .statusCode(200)
                .message("Shop items retrieved")
                .data(items)
                .build());
    }

    @PostMapping("/shop-items")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('" + PermissionConstants.SHOP_MANAGE + "')")
    public ResponseEntity<?> createShopItem(@RequestBody Map<String, Object> body) {
        String name = String.valueOf(body.getOrDefault("name", "")).trim();
        String code = String.valueOf(body.getOrDefault("code", "item-" + System.currentTimeMillis()));
        String description = String.valueOf(body.getOrDefault("description", name));
        ShopCategory category = ShopCategory.valueOf(String.valueOf(body.getOrDefault("category", "AVATAR_DECO")));
        ItemRarity rarity = ItemRarity.valueOf(String.valueOf(body.getOrDefault("rarity", "RARE")));
        CurrencyType currency = CurrencyType.valueOf(String.valueOf(body.getOrDefault("currencyType", "SPARK")));
        long price = Long.parseLong(String.valueOf(body.getOrDefault("price", 100)));

        ShopItem item = ShopItem.builder()
                .code(code)
                .name(name)
                .description(description)
                .category(category)
                .rarity(rarity)
                .currencyType(currency)
                .price(price)
                .active(true)
                .build();

        ShopItem saved = shopItemRepository.save(item);
        return ResponseEntity.ok(SuccessReponseDTO.builder()
                .timestamp(LocalDateTime.now())
                .statusCode(200)
                .message("Shop item created")
                .data(saved)
                .build());
    }

    @PatchMapping("/shop-items/{id}/toggle")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('" + PermissionConstants.SHOP_MANAGE + "')")
    public ResponseEntity<?> toggleShopItem(@PathVariable UUID id) {
        ShopItem item = shopItemRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("ShopItem not found"));
        item.setActive(!item.isActive());
        ShopItem saved = shopItemRepository.save(item);
        return ResponseEntity.ok(SuccessReponseDTO.builder()
                .timestamp(LocalDateTime.now())
                .statusCode(200)
                .message("Shop item toggled")
                .data(saved)
                .build());
    }

    @DeleteMapping("/shop-items/{id}")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('" + PermissionConstants.SHOP_MANAGE + "')")
    public ResponseEntity<?> deleteShopItem(@PathVariable UUID id) {
        shopItemRepository.deleteById(id);
        return ResponseEntity.ok(SuccessReponseDTO.builder()
                .timestamp(LocalDateTime.now())
                .statusCode(200)
                .message("Shop item deleted")
                .build());
    }

    @GetMapping("/payments")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('" + PermissionConstants.PAYMENT_VIEW + "')")
    @Transactional(readOnly = true)
    public ResponseEntity<?> getPaymentsOverview() {
        List<CrystalPackage> packages = crystalPackageRepository.findAll();
        List<PaymentOrder> orders = paymentOrderRepository.findAll(Sort.by(Sort.Direction.DESC, "id"));

        long totalRevenue = orders.stream()
                .filter(o -> o.getStatus() == PaymentStatus.SUCCESS)
                .mapToLong(PaymentOrder::getAmount)
                .sum();

        List<Map<String, Object>> orderDtos = orders.stream().map(o -> {
            Map<String, Object> m = new HashMap<>();
            m.put("id", o.getId());
            m.put("orderCode", o.getOrderCode());
            m.put("username", o.getUser() != null ? o.getUser().getUsername() : "unknown");
            m.put("packageName", o.getCrystalPackage() != null ? o.getCrystalPackage().getName() : "N/A");
            m.put("crystalAmount", o.getCrystalAmount());
            m.put("amount", o.getAmount());
            m.put("status", o.getStatus().name());
            return m;
        }).toList();

        return ResponseEntity.ok(SuccessReponseDTO.builder()
                .timestamp(LocalDateTime.now())
                .statusCode(200)
                .message("Payments overview retrieved")
                .data(Map.of(
                        "packages", packages,
                        "orders", orderDtos,
                        "totalRevenue", totalRevenue))
                .build());
    }

    @PatchMapping("/packages/{id}/toggle")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('" + PermissionConstants.PACKAGE_MANAGE + "')")
    public ResponseEntity<?> togglePackage(@PathVariable Long id) {
        CrystalPackage pkg = crystalPackageRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Package not found"));
        pkg.setIsActive(!Boolean.TRUE.equals(pkg.getIsActive()));
        CrystalPackage saved = crystalPackageRepository.save(pkg);
        return ResponseEntity.ok(SuccessReponseDTO.builder()
                .timestamp(LocalDateTime.now())
                .statusCode(200)
                .message("Package toggled")
                .data(saved)
                .build());
    }
}
