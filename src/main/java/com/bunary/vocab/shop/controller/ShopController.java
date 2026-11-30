package com.bunary.vocab.shop.controller;

import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.bunary.vocab.common.dto.SuccessReponseDTO;
import com.bunary.vocab.shop.dto.response.ShopOverviewResDTO;
import com.bunary.vocab.shop.service.IShopService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/shop")
@RequiredArgsConstructor
public class ShopController {

    private final IShopService shopService;

    @GetMapping
    public ResponseEntity<?> getShopOverview() {
        ShopOverviewResDTO result = shopService.getShopOverview();
        return ResponseEntity.ok(SuccessReponseDTO.builder()
                .statusCode(200)
                .message("Lấy dữ liệu cửa hàng thành công")
                .data(result)
                .build());
    }

    @PostMapping("/items/{itemId}/buy")
    public ResponseEntity<?> buyItem(@PathVariable UUID itemId) {
        ShopOverviewResDTO result = shopService.buyItem(itemId);
        return ResponseEntity.ok(SuccessReponseDTO.builder()
                .statusCode(200)
                .message("Mua vật phẩm thành công")
                .data(result)
                .build());
    }

    @PostMapping("/items/{itemId}/equip")
    public ResponseEntity<?> toggleEquip(@PathVariable UUID itemId) {
        ShopOverviewResDTO result = shopService.toggleEquip(itemId);
        return ResponseEntity.ok(SuccessReponseDTO.builder()
                .statusCode(200)
                .message("Cập nhật trang bị thành công")
                .data(result)
                .build());
    }

    @PostMapping("/items/{itemId}/use")
    public ResponseEntity<?> usePowerup(@PathVariable UUID itemId) {
        ShopOverviewResDTO result = shopService.usePowerup(itemId);
        return ResponseEntity.ok(SuccessReponseDTO.builder()
                .statusCode(200)
                .message("Sử dụng vật phẩm thành công")
                .data(result)
                .build());
    }
}
