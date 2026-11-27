package com.bunary.vocab.shop.service;

import java.util.UUID;

import com.bunary.vocab.shop.dto.response.ShopOverviewResDTO;

public interface IShopService {
    ShopOverviewResDTO getShopOverview();

    ShopOverviewResDTO buyItem(UUID itemId);

    ShopOverviewResDTO toggleEquip(UUID itemId);

    ShopOverviewResDTO usePowerup(UUID itemId);
}
