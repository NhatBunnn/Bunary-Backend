package com.bunary.vocab.ai.dto.request;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SuggestWordsReqDTO {
    private String topicType;    // "HEAD" (lấy từ tiêu đề & mô tả) hoặc "CUSTOM" (nội dung người dùng nhập)
    private String title;        // Tiêu đề của bộ từ (nếu HEAD)
    private String description;  // Mô tả của bộ từ (nếu HEAD)
    private String customPrompt; // Nội dung người dùng nhập (nếu CUSTOM)
    private String level;        // "A1", "A2", "B1", "B2", "C1", "C2", hoặc "ALL"
    private int count;           // 10, 20, 30
}
