package com.bunary.vocab.learning.dto.request;

import jakarta.validation.constraints.NotNull;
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
public class Sm2ReviewReqDTO {

    @NotNull(message = "wordId không được để trống")
    private Long wordId;

    /**
     * Điểm đánh giá chất lượng câu trả lời theo SM-2 (0 đến 5).
     * Nếu null, hệ thống tự động suy ra từ isCorrect và responseTimeMs.
     */
    private Integer grade;

    /**
     * Học viên trả lời đúng hay sai
     */
    private Boolean isCorrect;

    /**
     * Thời gian học viên suy nghĩ và trả lời (mili-giây)
     * < 3000ms: Nhanh, điểm q=5
     * < 7000ms: Trung bình, điểm q=4
     * >= 7000ms: Chậm, điểm q=3
     */
    private Integer responseTimeMs;
}
