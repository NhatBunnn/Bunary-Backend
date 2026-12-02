package com.bunary.vocab.chat.service;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.bunary.vocab.chat.dto.request.AddGroupMembersRequestDTO;
import com.bunary.vocab.chat.dto.request.CreateGroupRequestDTO;
import com.bunary.vocab.chat.dto.request.SendMessageRequestDTO;
import com.bunary.vocab.chat.dto.response.ChatMessageResDTO;
import com.bunary.vocab.chat.dto.response.ConversationResDTO;

public interface IChatMessageService {

    void sendMessage(SendMessageRequestDTO messageDto, String senderId);

    List<ConversationResDTO> getMyConversations();

    ConversationResDTO getOrCreateDirectConversation(String targetUserId);

    ConversationResDTO createGroupConversation(CreateGroupRequestDTO request);

    ConversationResDTO addMembersToGroup(String conversationId, AddGroupMembersRequestDTO request);

    void leaveGroup(String conversationId);

    void markAsRead(String conversationId);

    Page<ChatMessageResDTO> getMessages(String conversationId, Pageable pageable);
}
