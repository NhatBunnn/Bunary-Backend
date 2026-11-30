package com.bunary.vocab.setting.service;

import com.bunary.vocab.setting.dto.response.SettingResDTO;
import com.bunary.vocab.setting.dto.request.SettingReqDTO;

public interface ISettingService {
    SettingResDTO findByTypeAndCurrentUser(String type);

    SettingResDTO save(SettingReqDTO settingReqDTO);

    SettingResDTO update(SettingReqDTO settingReqDTO);
}
