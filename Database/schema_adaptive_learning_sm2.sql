-- ==============================================================================
-- BUNARY DATABASE MIGRATION SCRIPT
-- Chức năng: Hệ thống Học Thích Ứng (Adaptive Learning) & Lộ trình 3 Chặng SM-2
-- Tác giả: Bunary Architecture Team
-- ==============================================================================

USE bunary;

-- ------------------------------------------------------------------------------
-- 1. BẢNG TIẾN TRÌNH TỪNG TỪ & THUẬT TOÁN SM-2 (user_word_progress)
-- Mục đích: 
--   - Lưu lịch sử ghi nhớ của từng từ cho từng học viên.
--   - Chạy thuật toán SuperMemo-2 (SM-2): tính toán ngày ôn tập chống quên (next_review_date).
--   - Cung cấp dữ liệu để vẽ trực tiếp Thanh Chẩn Đoán Trí Nhớ (X-quang) 3 màu xanh - vàng - đỏ.
-- ------------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS user_word_progress (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL COMMENT 'ID của học viên',
    word_id BIGINT NOT NULL COMMENT 'ID của từ vựng cụ thể',
    
    -- Các tham số toán học của thuật toán SM-2:
    repetitions INT NOT NULL DEFAULT 0 COMMENT 'Số lần đã nhớ đúng liên tiếp (n)',
    easiness_factor DOUBLE NOT NULL DEFAULT 2.5 COMMENT 'Hệ số dễ nhớ (EF, mặc định 2.5, tối thiểu 1.3)',
    interval_days INT NOT NULL DEFAULT 1 COMMENT 'Khoảng cách ngày ôn tập tiếp theo (I)',
    next_review_date DATE NOT NULL COMMENT 'Ngày đến hạn cần ôn tập (Hôm nay + interval_days)',
    
    -- Trạng thái chẩn đoán trí nhớ (X-quang):
    -- 'LEARNED': Đã thuộc (🟢)
    -- 'LEARNING': Đang học / Nhớ chật vật (🟡)
    -- 'UNLEARNED': Chưa biết / Hay quên (🔴)
    status VARCHAR(20) NOT NULL DEFAULT 'UNLEARNED' COMMENT 'Trạng thái trí nhớ (LEARNED, LEARNING, UNLEARNED)',
    
    last_reviewed_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT 'Thời điểm cuối cùng tương tác với từ này',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT 'Thời điểm bắt đầu học từ này',

    -- RÀNG BUỘC TOÀN VẸN DỮ LIỆU
    CONSTRAINT fk_uwp_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_uwp_word FOREIGN KEY (word_id) REFERENCES words(id) ON DELETE CASCADE,
    
    -- Một user chỉ có duy nhất 1 bản ghi tiến trình cho 1 từ
    UNIQUE KEY uk_user_word (user_id, word_id),
    
    -- CHỈ MỤC TỐI ƯU TRUY VẤN: Quét danh sách từ cần ôn hôm nay chỉ trong 1 mili-giây
    INDEX idx_user_next_review (user_id, next_review_date),
    INDEX idx_user_status (user_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Tiến trình trí nhớ từng từ theo thuật toán SM-2';


-- ------------------------------------------------------------------------------
-- 2. BẢNG TIẾN TRÌNH LỘ TRÌNH 3 CHẶNG & ĐUA TOP (user_roadmap_progress)
-- Mục đích:
--   - Quản lý mở khóa tuần tự: Trạm 1 (Flashcard) -> Trạm 2 (Trắc nghiệm) -> Trạm 3 (Thử thách) -> Mastered.
--   - Lưu kỷ lục thời gian làm bài của Trạm 3 để vinh danh lên Bảng Vàng Cao Thủ (Top 5 Leaderboard).
-- ------------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS user_roadmap_progress (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL COMMENT 'ID của học viên',
    wordset_id BIGINT NOT NULL COMMENT 'ID của bộ từ vựng',
    
    -- Vị trí hiện tại trong lộ trình:
    -- 1: Trạm 1 (Flashcard)
    -- 2: Trạm 2 (Multiple Choice)
    -- 3: Trạm 3 (Test Mode tính giờ)
    -- 4: Tốt nghiệp Bộ từ (Mastered)
    current_step INT NOT NULL DEFAULT 1 COMMENT 'Trạm hiện tại người học đang mở (1, 2, 3, 4)',
    
    -- Điều kiện vượt Trạm 1: Lật 100% thẻ flashcard
    stage1_completed BOOLEAN NOT NULL DEFAULT FALSE COMMENT 'Đã lật 100% Flashcard Trạm 1 chưa',
    
    -- Điều kiện vượt Trạm 2: Điểm trắc nghiệm >= 80%
    stage2_highest_score INT NOT NULL DEFAULT 0 COMMENT 'Điểm trắc nghiệm cao nhất ở Trạm 2 (%)',
    
    -- Điều kiện vượt Trạm 3: Điểm thi thử thách >= 80%
    stage3_highest_score INT NOT NULL DEFAULT 0 COMMENT 'Điểm thi thử thách cao nhất ở Trạm 3 (%)',
    stage3_duration_seconds INT NOT NULL DEFAULT 0 COMMENT 'Thời gian hoàn thành Trạm 3 (giây - dùng xếp hạng Top)',
    
    -- Trạng thái Tốt nghiệp:
    is_mastered BOOLEAN NOT NULL DEFAULT FALSE COMMENT 'Đã được đóng dấu tốt nghiệp bộ từ (Mastered)',
    unlocked_story BOOLEAN NOT NULL DEFAULT FALSE COMMENT 'Đã mở khóa phần thưởng truyện AI Storyteller chưa',
    
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    -- RÀNG BUỘC TOÀN VẸN
    CONSTRAINT fk_urp_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_urp_wordset FOREIGN KEY (wordset_id) REFERENCES wordsets(id) ON DELETE CASCADE,
    
    UNIQUE KEY uk_user_wordset_roadmap (user_id, wordset_id),
    
    -- CHỈ MỤC TỐI ƯU CHO BẢNG VÀNG TOP 5:
    -- Lọc nhanh top người có điểm Trạm 3 cao nhất và thời gian thi nhanh nhất
    INDEX idx_roadmap_leaderboard (wordset_id, stage3_highest_score DESC, stage3_duration_seconds ASC)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Tiến trình vượt 3 trạm và bảng xếp hạng cao thủ';


-- ------------------------------------------------------------------------------
-- 3. BẢNG BỘ NHỚ ĐỆM MẨU CHUYỆN AI STORYTELLER (wordset_ai_stories)
-- Mục đích:
--   - Lưu lại các mẩu chuyện ngữ cảnh do Gemini 2.5 Flash sinh ra từ danh sách từ vựng.
--   - Giúp tiết kiệm 100% chi phí token: người học mở lại mẩu chuyện không cần gọi lại API.
-- ------------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS wordset_ai_stories (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    wordset_id BIGINT NOT NULL COMMENT 'Bộ từ vựng tương ứng',
    user_id BIGINT NULL COMMENT 'ID người học (NULL nếu là mẩu chuyện chung cho bộ từ)',
    
    title VARCHAR(255) NOT NULL DEFAULT 'A Day in the Life' COMMENT 'Tiêu đề câu chuyện',
    story_en TEXT NOT NULL COMMENT 'Nội dung câu chuyện bằng tiếng Anh',
    story_vi TEXT NULL COMMENT 'Bản dịch nghĩa tiếng Việt kèm chú thích',
    highlight_words VARCHAR(500) NOT NULL COMMENT 'Danh sách từ khóa được lồng ghép (ví dụ: resilient,scalability,agile)',
    
    likes_count INT NOT NULL DEFAULT 0 COMMENT 'Lượt yêu thích mẩu chuyện',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_was_wordset FOREIGN KEY (wordset_id) REFERENCES wordsets(id) ON DELETE CASCADE,
    CONSTRAINT fk_was_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE SET NULL,
    
    INDEX idx_story_wordset (wordset_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Bộ nhớ đệm mẩu chuyện liên kết từ vựng do AI sinh ra';
