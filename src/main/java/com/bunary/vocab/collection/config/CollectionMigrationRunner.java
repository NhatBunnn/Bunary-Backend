package com.bunary.vocab.collection.config;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
@RequiredArgsConstructor
public class CollectionMigrationRunner implements ApplicationRunner {

    private final JdbcTemplate jdbcTemplate;

    @Override
    public void run(ApplicationArguments args) {
        try {
            String sql = """
                INSERT INTO collection_items (collection_id, item_type, item_id, snapshot_title, sort_order, created_at, updated_at)
                SELECT cw.collection_id, 'WORDSET', cw.wordset_id, w.title, 0, NOW(), NOW()
                FROM collection_wordset cw
                LEFT JOIN word_sets w ON w.id = cw.wordset_id
                WHERE NOT EXISTS (
                    SELECT 1 FROM collection_items ci
                    WHERE ci.collection_id = cw.collection_id
                      AND ci.item_type = 'WORDSET'
                      AND ci.item_id = cw.wordset_id
                )
                """;
            int migrated = jdbcTemplate.update(sql);
            if (migrated > 0) {
                log.info("Migrated {} legacy collection_wordset rows into collection_items", migrated);
            }
        } catch (Exception ex) {
            log.debug("Skipping legacy collection_wordset migration: {}", ex.getMessage());
        }
    }
}
