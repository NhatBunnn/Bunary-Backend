package com.bunary.vocab.chat.service.impl;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import com.bunary.vocab.chat.dto.request.AddGroupMembersRequestDTO;
import com.bunary.vocab.chat.dto.request.CreateGroupRequestDTO;
import com.bunary.vocab.chat.dto.request.SendMessageRequestDTO;
import com.bunary.vocab.chat.dto.response.ChatMessageResDTO;
import com.bunary.vocab.chat.dto.response.ChatParticipantDTO;
import com.bunary.vocab.chat.dto.response.ConversationResDTO;
import com.bunary.vocab.chat.model.ChatMessage;
import com.bunary.vocab.chat.model.Conversation;
import com.bunary.vocab.chat.model.enums.ConversationType;
import com.bunary.vocab.chat.model.enums.MessageType;
import com.bunary.vocab.chat.repository.ChatMessageRepository;
import com.bunary.vocab.chat.repository.ConversationRepository;
import com.bunary.vocab.chat.service.IChatMessageService;
import com.bunary.vocab.code.ErrorCode;
import com.bunary.vocab.exception.ApiException;
import com.bunary.vocab.security.SecurityUtil;
import com.bunary.vocab.user.model.User;
import com.bunary.vocab.user.repository.UserRepository;

import lombok.AllArgsConstructor;

@AllArgsConstructor
@Service
public class ChatMessageService implements IChatMessageService {

    private final ChatMessageRepository chatMessageRepository;
    private final ConversationRepository conversationRepository;
    private final UserRepository userRepository;
    private final SimpMessagingTemplate messagingTemplate;
    private final SecurityUtil securityUtil;

    private String requireCurrentUserId() {
        return securityUtil.getCurrentUser()
                .orElseThrow(() -> new ApiException(ErrorCode.AUTH_INVALID));
    }

    private String buildDirectKey(String userA, String userB) {
        return userA.compareTo(userB) <= 0 ? userA + "_" + userB : userB + "_" + userA;
    }

    private User findUserOrThrow(String userId) {
        UUID uuid;
        try {
            uuid = UUID.fromString(userId);
        } catch (IllegalArgumentException e) {
            throw new ApiException(ErrorCode.BAD_REQUEST);
        }
        return userRepository.findById(uuid)
                .orElseThrow(() -> new ApiException(ErrorCode.USER_NOT_FOUND));
    }

    private Map<String, User> loadUserMap(CollectionOfIds ids) {
        if (ids.uuids.isEmpty()) {
            return Collections.emptyMap();
        }
        return userRepository.findAllById(ids.uuids).stream()
                .collect(Collectors.toMap(u -> u.getId().toString(), u -> u));
    }

    private static class CollectionOfIds {
        final List<UUID> uuids = new ArrayList<>();

        CollectionOfIds(Iterable<String> rawIds) {
            for (String id : rawIds) {
                if (id == null) continue;
                try {
                    uuids.add(UUID.fromString(id));
                } catch (IllegalArgumentException ignored) {
                }
            }
        }
    }

    private ChatParticipantDTO toParticipantDTO(User user) {
        return ChatParticipantDTO.builder()
                .id(user.getId().toString())
                .fullName(user.getFullName())
                .username(user.getUsername())
                .avatar(user.getAvatar())
                .build();
    }

    private ConversationResDTO toConversationDTO(Conversation conv, String currentUserId, Map<String, User> userMap) {
        List<ChatParticipantDTO> participants = conv.getParticipantIds().stream()
                .map(userMap::get)
                .filter(Objects::nonNull)
                .map(this::toParticipantDTO)
                .collect(Collectors.toList());

        int unread = conv.getUnreadCounts() != null
                ? conv.getUnreadCounts().getOrDefault(currentUserId, 0)
                : 0;

        return ConversationResDTO.builder()
                .id(conv.getId())
                .type(conv.getType())
                .name(conv.getName())
                .avatar(conv.getAvatar())
                .createdBy(conv.getCreatedBy())
                .participants(participants)
                .lastMessageContent(conv.getLastMessageContent())
                .lastMessageSenderId(conv.getLastMessageSenderId())
                .lastMessageAt(conv.getLastMessageAt())
                .unreadCount(unread)
                .createdAt(conv.getCreatedAt())
                .build();
    }

    private ChatMessageResDTO toMessageDTO(ChatMessage msg, User sender) {
        return ChatMessageResDTO.builder()
                .id(msg.getId())
                .conversationId(msg.getConversationId())
                .messageContent(msg.getMessageContent())
                .senderId(msg.getSenderId())
                .senderName(sender != null ? sender.getFullName() : null)
                .senderAvatar(sender != null ? sender.getAvatar() : null)
                .receiverId(msg.getReceiverId())
                .type(msg.getType())
                .timestamp(msg.getTimestamp())
                .build();
    }

    private void broadcastMessageToParticipants(Conversation conv, ChatMessageResDTO dto) {
        for (String participantId : conv.getParticipantIds()) {
            messagingTemplate.convertAndSendToUser(
                    participantId,
                    "/queue/messages",
                    dto);
        }
    }

    private Conversation getOrCreateDirectEntity(String senderId, String targetUserId) {
        if (senderId.equals(targetUserId)) {
            throw new ApiException(ErrorCode.BAD_REQUEST);
        }
        findUserOrThrow(targetUserId);

        String directKey = buildDirectKey(senderId, targetUserId);
        return conversationRepository.findByDirectKey(directKey).orElseGet(() -> {
            Instant now = Instant.now();
            List<String> participants = new ArrayList<>();
            participants.add(senderId);
            participants.add(targetUserId);

            Conversation created = Conversation.builder()
                    .type(ConversationType.DIRECT)
                    .directKey(directKey)
                    .createdBy(senderId)
                    .participantIds(participants)
                    .unreadCounts(new HashMap<>())
                    .createdAt(now)
                    .updatedAt(now)
                    .lastMessageAt(now)
                    .build();
            return conversationRepository.save(created);
        });
    }

    @Override
    public List<ConversationResDTO> getMyConversations() {
        String currentUserId = requireCurrentUserId();
        List<Conversation> conversations = conversationRepository
                .findByParticipantIdsContainingOrderByLastMessageAtDesc(currentUserId);

        Set<String> allUserIds = conversations.stream()
                .flatMap(c -> c.getParticipantIds().stream())
                .collect(Collectors.toSet());

        Map<String, User> userMap = loadUserMap(new CollectionOfIds(allUserIds));

        return conversations.stream()
                .map(c -> toConversationDTO(c, currentUserId, userMap))
                .collect(Collectors.toList());
    }

    @Override
    public ConversationResDTO getOrCreateDirectConversation(String targetUserId) {
        String currentUserId = requireCurrentUserId();
        Conversation conv = getOrCreateDirectEntity(currentUserId, targetUserId);
        Map<String, User> userMap = loadUserMap(new CollectionOfIds(conv.getParticipantIds()));
        return toConversationDTO(conv, currentUserId, userMap);
    }

    @Override
    public ConversationResDTO createGroupConversation(CreateGroupRequestDTO request) {
        String currentUserId = requireCurrentUserId();
        String trimmedName = request.getName().trim();
        if (trimmedName.isEmpty()) {
            throw new ApiException(ErrorCode.BAD_REQUEST);
        }

        Set<String> memberSet = new LinkedHashSet<>();
        memberSet.add(currentUserId);
        if (request.getMemberIds() != null) {
            for (String id : request.getMemberIds()) {
                if (id != null && !id.isBlank()) {
                    memberSet.add(id.trim());
                }
            }
        }

        if (memberSet.size() < 2) {
            throw new ApiException(ErrorCode.BAD_REQUEST);
        }

        Map<String, User> userMap = loadUserMap(new CollectionOfIds(memberSet));
        if (userMap.size() != memberSet.size()) {
            throw new ApiException(ErrorCode.USER_NOT_FOUND);
        }

        Instant now = Instant.now();
        User creator = userMap.get(currentUserId);
        String systemText = (creator != null ? creator.getFullName() : "Ai đó")
                + " đã tạo nhóm \"" + trimmedName + "\"";

        Map<String, Integer> unread = new HashMap<>();
        for (String pid : memberSet) {
            if (!pid.equals(currentUserId)) {
                unread.put(pid, 1);
            }
        }

        Conversation conv = Conversation.builder()
                .type(ConversationType.GROUP)
                .name(trimmedName)
                .createdBy(currentUserId)
                .participantIds(new ArrayList<>(memberSet))
                .lastMessageContent(systemText)
                .lastMessageSenderId(currentUserId)
                .lastMessageAt(now)
                .unreadCounts(unread)
                .createdAt(now)
                .updatedAt(now)
                .build();
        conv = conversationRepository.save(conv);

        ChatMessage sysMsg = ChatMessage.builder()
                .conversationId(conv.getId())
                .senderId(currentUserId)
                .messageContent(systemText)
                .type(MessageType.SYSTEM)
                .timestamp(now)
                .build();
        sysMsg = chatMessageRepository.save(sysMsg);

        broadcastMessageToParticipants(conv, toMessageDTO(sysMsg, creator));

        return toConversationDTO(conv, currentUserId, userMap);
    }

    @Override
    public ConversationResDTO addMembersToGroup(String conversationId, AddGroupMembersRequestDTO request) {
        String currentUserId = requireCurrentUserId();
        Conversation conv = conversationRepository.findById(conversationId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND));

        if (conv.getType() != ConversationType.GROUP || !conv.getParticipantIds().contains(currentUserId)) {
            throw new ApiException(ErrorCode.FORBIDDEN);
        }

        Set<String> existing = new LinkedHashSet<>(conv.getParticipantIds());
        List<String> newlyAdded = new ArrayList<>();
        for (String id : request.getMemberIds()) {
            if (id != null && !id.isBlank() && existing.add(id.trim())) {
                newlyAdded.add(id.trim());
            }
        }

        if (newlyAdded.isEmpty()) {
            Map<String, User> userMap = loadUserMap(new CollectionOfIds(conv.getParticipantIds()));
            return toConversationDTO(conv, currentUserId, userMap);
        }

        Map<String, User> userMap = loadUserMap(new CollectionOfIds(existing));
        if (userMap.size() != existing.size()) {
            throw new ApiException(ErrorCode.USER_NOT_FOUND);
        }

        Instant now = Instant.now();
        User actor = userMap.get(currentUserId);
        String addedNames = newlyAdded.stream()
                .map(id -> userMap.get(id) != null ? userMap.get(id).getFullName() : "Thành viên")
                .collect(Collectors.joining(", "));
        String systemText = (actor != null ? actor.getFullName() : "Ai đó")
                + " đã thêm " + addedNames + " vào nhóm";

        conv.setParticipantIds(new ArrayList<>(existing));
        conv.setLastMessageContent(systemText);
        conv.setLastMessageSenderId(currentUserId);
        conv.setLastMessageAt(now);
        conv.setUpdatedAt(now);
        conv = conversationRepository.save(conv);

        ChatMessage sysMsg = ChatMessage.builder()
                .conversationId(conv.getId())
                .senderId(currentUserId)
                .messageContent(systemText)
                .type(MessageType.SYSTEM)
                .timestamp(now)
                .build();
        sysMsg = chatMessageRepository.save(sysMsg);

        broadcastMessageToParticipants(conv, toMessageDTO(sysMsg, actor));

        return toConversationDTO(conv, currentUserId, userMap);
    }

    @Override
    public void leaveGroup(String conversationId) {
        String currentUserId = requireCurrentUserId();
        Conversation conv = conversationRepository.findById(conversationId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND));

        if (conv.getType() != ConversationType.GROUP || !conv.getParticipantIds().contains(currentUserId)) {
            throw new ApiException(ErrorCode.FORBIDDEN);
        }

        User actor = findUserOrThrow(currentUserId);
        conv.getParticipantIds().remove(currentUserId);
        if (conv.getUnreadCounts() != null) {
            conv.getUnreadCounts().remove(currentUserId);
        }

        if (conv.getParticipantIds().isEmpty()) {
            conversationRepository.delete(conv);
            return;
        }

        Instant now = Instant.now();
        String systemText = actor.getFullName() + " đã rời khỏi nhóm";
        conv.setLastMessageContent(systemText);
        conv.setLastMessageSenderId(currentUserId);
        conv.setLastMessageAt(now);
        conv.setUpdatedAt(now);
        conversationRepository.save(conv);

        ChatMessage sysMsg = ChatMessage.builder()
                .conversationId(conv.getId())
                .senderId(currentUserId)
                .messageContent(systemText)
                .type(MessageType.SYSTEM)
                .timestamp(now)
                .build();
        sysMsg = chatMessageRepository.save(sysMsg);

        broadcastMessageToParticipants(conv, toMessageDTO(sysMsg, actor));
    }

    @Override
    public void markAsRead(String conversationId) {
        String currentUserId = requireCurrentUserId();
        Conversation conv = conversationRepository.findById(conversationId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND));

        if (!conv.getParticipantIds().contains(currentUserId)) {
            throw new ApiException(ErrorCode.FORBIDDEN);
        }

        if (conv.getUnreadCounts() == null) {
            conv.setUnreadCounts(new HashMap<>());
        }
        conv.getUnreadCounts().put(currentUserId, 0);
        conversationRepository.save(conv);
    }

    @Override
    public void sendMessage(SendMessageRequestDTO messageDto, String senderId) {
        if (senderId == null || senderId.isBlank()) {
            throw new ApiException(ErrorCode.AUTH_INVALID);
        }
        if (messageDto == null || messageDto.getMessageContent() == null
                || messageDto.getMessageContent().trim().isEmpty()) {
            return;
        }

        String content = messageDto.getMessageContent().trim();
        if (content.length() > 2000) {
            content = content.substring(0, 2000);
        }

        Conversation conv;
        if (messageDto.getConversationId() != null && !messageDto.getConversationId().isBlank()) {
            conv = conversationRepository.findById(messageDto.getConversationId())
                    .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND));
            if (!conv.getParticipantIds().contains(senderId)) {
                throw new ApiException(ErrorCode.FORBIDDEN);
            }
        } else if (messageDto.getReceiverId() != null && !messageDto.getReceiverId().isBlank()) {
            conv = getOrCreateDirectEntity(senderId, messageDto.getReceiverId());
        } else {
            throw new ApiException(ErrorCode.BAD_REQUEST);
        }

        Instant now = Instant.now();
        ChatMessage chatMessage = ChatMessage.builder()
                .conversationId(conv.getId())
                .senderId(senderId)
                .receiverId(messageDto.getReceiverId())
                .messageContent(content)
                .type(MessageType.TEXT)
                .timestamp(now)
                .build();
        chatMessage = chatMessageRepository.save(chatMessage);

        if (conv.getUnreadCounts() == null) {
            conv.setUnreadCounts(new HashMap<>());
        }
        for (String pid : conv.getParticipantIds()) {
            if (!pid.equals(senderId)) {
                conv.getUnreadCounts().put(pid, conv.getUnreadCounts().getOrDefault(pid, 0) + 1);
            }
        }
        conv.setLastMessageContent(content);
        conv.setLastMessageSenderId(senderId);
        conv.setLastMessageAt(now);
        conv.setUpdatedAt(now);
        conversationRepository.save(conv);

        User sender = userRepository.findById(UUID.fromString(senderId)).orElse(null);
        ChatMessageResDTO outDto = toMessageDTO(chatMessage, sender);
        broadcastMessageToParticipants(conv, outDto);
    }

    @Override
    public Page<ChatMessageResDTO> getMessages(String conversationId, Pageable pageable) {
        String currentUserId = requireCurrentUserId();
        Conversation conv = conversationRepository.findById(conversationId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND));

        if (!conv.getParticipantIds().contains(currentUserId)) {
            throw new ApiException(ErrorCode.FORBIDDEN);
        }

        Page<ChatMessage> chatMessagePage = chatMessageRepository
                .findByConversationIdOrderByTimestampDesc(conversationId, pageable);

        Set<String> senderIds = chatMessagePage.stream()
                .map(ChatMessage::getSenderId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Map<String, User> userMap = loadUserMap(new CollectionOfIds(senderIds));

        List<ChatMessageResDTO> dtoList = chatMessagePage.stream()
                .map(msg -> toMessageDTO(msg, userMap.get(msg.getSenderId())))
                .collect(Collectors.toList());

        return new PageImpl<>(dtoList, pageable, chatMessagePage.getTotalElements());
    }
}
