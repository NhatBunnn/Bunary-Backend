package com.bunary.vocab.learning.dto.request;

import java.util.UUID;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RoadmapUpdateReqDTO {

    /**
     * Phiên học 1 lần do Server cấp (dùng để chống replay & tua nhanh cho Trạm 1 & 2)
     */
    private UUID sessionId;

    /**
     * Trạm muốn cập nhật (1: Flashcard, 2: Trắc nghiệm, 3: Thử thách, 4: Mastered)
     */
    private Integer step;

    /**
     * Đánh dấu đã lật đủ 100% thẻ ở Trạm 1
     */
    private Boolean stage1Completed;

    /**
     * Điểm trắc nghiệm đạt được ở Trạm 2 (%)
     */
    private Integer stage2Score;

    /**
     * Điểm thi đạt được ở Trạm 3 (%)
     */
    private Integer stage3Score;

    /**
     * Thời gian hoàn thành Trạm 3 (giây) để đua top Leaderboard
     */
    private Integer stage3DurationSeconds;
}
