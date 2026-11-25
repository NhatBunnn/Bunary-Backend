package com.bunary.vocab.learning.dto.response;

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
public class MemoryDiagnosticResDTO {
    private Long wordSetId;
    private int totalWords;

    /**
     * Số từ đã thuộc (🟢 Xanh lá)
     */
    private int learnedCount;

    /**
     * Số từ đang học / nhớ chật vật (🟡 Vàng)
     */
    private int learningCount;

    /**
     * Số từ chưa học / hay quên (🔴 Đỏ)
     */
    private int unlearnedCount;

    private double learnedPercent;
    private double learningPercent;
    private double unlearnedPercent;
}
