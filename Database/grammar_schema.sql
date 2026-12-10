-- ==============================================================================
-- BUNARY GRAMMAR SCHEMA (Phase 1: Content CMS)
-- Chỉ gồm 3 bảng nội dung: grammar_collections, grammar_lessons, grammar_sections.
-- (grammar_exercises & user_grammar_lesson_progress sẽ bổ sung ở Phase 2)
-- ==============================================================================

USE bunary;

CREATE TABLE IF NOT EXISTS grammar_collections (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    stt VARCHAR(10) NOT NULL UNIQUE COMMENT 'Mã thứ tự hiển thị: 01..60',
    stage_code VARCHAR(30) NOT NULL COMMENT 'Mã giai đoạn: stage-1..stage-6',
    en VARCHAR(200) NOT NULL,
    vi VARCHAR(200) NOT NULL,
    scope TEXT NULL,
    groups_json JSON NULL COMMENT 'Metadata các nhóm bài học con nếu có',
    is_published BOOLEAN NOT NULL DEFAULT FALSE,
    sort_order INT NOT NULL DEFAULT 0,
    status VARCHAR(20) DEFAULT 'ACTIVE',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_gc_published_stage (is_published, stage_code, sort_order)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS grammar_lessons (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    collection_id BIGINT NOT NULL,
    slug VARCHAR(100) NOT NULL COMMENT 'main hoặc slug bài con (VD: present-simple)',
    order_label VARCHAR(10) NOT NULL DEFAULT '01',
    group_key VARCHAR(100) NULL,
    group_label VARCHAR(150) NULL,
    en VARCHAR(200) NOT NULL,
    vi VARCHAR(200) NOT NULL,
    formula VARCHAR(255) NULL,
    intro TEXT NULL,
    content_html LONGTEXT NULL,
    xray_sentences_json JSON NULL,
    pos_legend_json JSON NULL,
    sort_order INT NOT NULL DEFAULT 0,
    status VARCHAR(20) DEFAULT 'ACTIVE',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_gl_collection FOREIGN KEY (collection_id) REFERENCES grammar_collections(id) ON DELETE CASCADE,
    UNIQUE KEY uk_gl_col_slug (collection_id, slug),
    INDEX idx_gl_col_sort (collection_id, sort_order)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS grammar_sections (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    lesson_id BIGINT NOT NULL,
    section_key VARCHAR(50) NOT NULL,
    badge VARCHAR(50) NOT NULL,
    title VARCHAR(255) NOT NULL,
    summary TEXT NULL,
    quiz_label VARCHAR(150) NULL,
    items_json JSON NOT NULL,
    sort_order INT NOT NULL DEFAULT 0,
    status VARCHAR(20) DEFAULT 'ACTIVE',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_gs_lesson FOREIGN KEY (lesson_id) REFERENCES grammar_lessons(id) ON DELETE CASCADE,
    UNIQUE KEY uk_gs_lesson_key (lesson_id, section_key),
    INDEX idx_gs_lesson_sort (lesson_id, sort_order)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
