package com.bunary.vocab.chat.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.bunary.vocab.chat.dto.response.ChatMessageResDTO;

public interface IChatMessageService {
    void sendMessage(ChatMessageResDTO chatMessageResDTO);

    Page<ChatMessageResDTO> findAllChatMessages(String receiverId, Pageable pageable);
}
