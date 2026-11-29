package com.bunary.vocab.config;

import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
@RequiredArgsConstructor
public class MediaEnumColumnMigrator {

    private final JdbcTemplate jdbcTemplate;

    @EventListener(ApplicationReadyEvent.class)
    public void widenMediaEnumColumns() {
        try {
            jdbcTemplate.execute(
                    "ALTER TABLE medias MODIFY COLUMN target_type VARCHAR(50), MODIFY COLUMN usage_type VARCHAR(50), MODIFY COLUMN provider VARCHAR(50)");
        } catch (Exception ex) {
            log.debug("Skipped medias enum column migration: {}", ex.getMessage());
        }
    }
}
