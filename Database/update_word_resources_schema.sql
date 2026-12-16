-- Cập nhật cấu trúc kho từ điển Word Resources chuẩn 3NF cho Bunary

-- 1. Bảng chính word_resources
DROP TABLE IF EXISTS word_example_resources;
DROP TABLE IF EXISTS word_image_resources;
DROP TABLE IF EXISTS word_resources;

CREATE TABLE word_resources (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    word VARCHAR(100) NOT NULL UNIQUE,          -- Từ vựng (vd: "water")
    
    ipa VARCHAR(100),                        -- Phiên âm IPA chuẩn
    audio VARCHAR(500),                      -- Link phát âm audio mp3
    
    part_of_speech VARCHAR(50),                 -- Loại từ (noun, verb, adjective,...)
    definition TEXT,                            -- Định nghĩa giải thích bằng tiếng Anh
    meaning TEXT NOT NULL,                      -- Nghĩa tiếng Việt
    
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX idx_word_resources_word ON word_resources(word);

-- 2. Bảng ví dụ ngữ cảnh word_example_resources (1 - N)
CREATE TABLE word_example_resources (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    word_resource_id BIGINT NOT NULL,
    sentence TEXT NOT NULL,                     -- Câu ví dụ tiếng Anh
    translation TEXT,                           -- Dịch câu ví dụ sang tiếng Việt
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_wre_word_resource FOREIGN KEY (word_resource_id) REFERENCES word_resources(id) ON DELETE CASCADE
);
CREATE INDEX idx_wre_resource_id ON word_example_resources(word_resource_id);

-- 3. Bảng kho ảnh minh họa word_image_resources (1 - N)
CREATE TABLE word_image_resources (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    word_resource_id BIGINT NOT NULL,
    url VARCHAR(500) NOT NULL,                  -- Đường dẫn ảnh (URL hoặc relative path)
    media_type VARCHAR(50) DEFAULT 'IMAGE',
    is_primary BOOLEAN DEFAULT FALSE,           -- Đánh dấu ảnh đại diện chính
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_wri_word_resource FOREIGN KEY (word_resource_id) REFERENCES word_resources(id) ON DELETE CASCADE
);
CREATE INDEX idx_wri_resource_id ON word_image_resources(word_resource_id);

-- 4. Bổ sung trường example & example_meaning cho bảng words (nếu chưa có)
-- ALTER TABLE words ADD COLUMN IF NOT EXISTS example TEXT;
-- ALTER TABLE words ADD COLUMN IF NOT EXISTS example_meaning TEXT;
