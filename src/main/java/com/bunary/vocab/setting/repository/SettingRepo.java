package com.bunary.vocab.setting.repository;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.bunary.vocab.setting.model.Setting;

public interface SettingRepo extends JpaRepository<Setting, Long> {

    Setting findByUserIdAndType(UUID userId, String type);

}
