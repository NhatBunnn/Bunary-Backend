package com.bunary.vocab.ai.dto.request;

import com.bunary.vocab.learning.dto.request.GenerateStoryReqDTO;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Payload lưu trong AiQueueTicket cho tác vụ tạo truyện tranh AI.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AiStoryQueuePayload {
    private Long wordSetId;
    private GenerateStoryReqDTO req;
}
