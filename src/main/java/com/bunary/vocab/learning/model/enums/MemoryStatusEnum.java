package com.bunary.vocab.learning.model.enums;

/**
 * Trạng thái chẩn đoán trí nhớ theo thuật toán SM-2 (X-quang trí nhớ)
 */
public enum MemoryStatusEnum {
    /**
     * Đã thuộc (Xanh lá 🟢) - Đã ghi nhớ vững chắc sau nhiều chu kỳ lặp lại SM-2
     */
    LEARNED,

    /**
     * Đang học / Nhớ chật vật (Vàng 🟡) - Đang trong chu kỳ củng cố trí nhớ
     */
    LEARNING,

    /**
     * Chưa thuộc / Hay quên (Đỏ 🔴) - Từ mới chưa học hoặc quên khi kiểm tra
     */
    UNLEARNED
}
