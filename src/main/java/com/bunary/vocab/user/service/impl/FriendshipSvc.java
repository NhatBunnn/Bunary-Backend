package com.bunary.vocab.user.service.impl;

import java.util.List;
import java.util.UUID;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import com.bunary.vocab.code.ErrorCode;
import com.bunary.vocab.user.dto.response.UserResponseDTO;
import com.bunary.vocab.exception.ApiException;
import com.bunary.vocab.user.mapper.UserMapper;
import com.bunary.vocab.user.model.User;
import com.bunary.vocab.user.repository.UserRepository;
import com.bunary.vocab.security.SecurityUtil;
import com.bunary.vocab.user.dto.event.ActorEventDTO;
import com.bunary.vocab.user.dto.event.FriendRequestAcceptedEvent;
import com.bunary.vocab.user.dto.event.FriendRequestSentEvent;
import com.bunary.vocab.user.dto.response.FriendshipResDTO;
import com.bunary.vocab.user.model.Friendship;
import com.bunary.vocab.user.model.enums.FriendshipStatusEnum;
import com.bunary.vocab.user.repository.FriendshipRepo;
import com.bunary.vocab.user.service.IFriendshipSvc;

import lombok.AllArgsConstructor;

@Service
@AllArgsConstructor
public class FriendshipSvc implements IFriendshipSvc {
    // Repository
    private final FriendshipRepo friendshipRepo;
    private final UserRepository userRepo;

    // Mapper
    private final UserMapper userMapper;

    // SecurityUtil
    private final SecurityUtil securityUtil;

    // Event Publisher
    private final ApplicationEventPublisher publisher;

    @Override
    public void sendFriendRequest(UUID addresseeId) {

        // Get current UserId
        UUID currUserId = this.securityUtil.getCurrentUserId();

        // Check current user and addressee are not the same
        if (addresseeId.equals(currUserId)) {
            throw new ApiException(ErrorCode.BAD_REQUEST);
        }

        User currentUser = this.userRepo.findById(currUserId)
                .orElseThrow(() -> new ApiException(ErrorCode.USER_NOT_FOUND));

        // Check friendship status
        Friendship existingFriendship = this.friendshipRepo.findBetween(currUserId, addresseeId)
                .orElse(null);

        if (existingFriendship != null) {
            if (existingFriendship.getFriendshipStatus() == FriendshipStatusEnum.PENDING) {
                throw new ApiException(ErrorCode.FRIEND_REQUEST_ALREADY_EXISTS);
            }
            if (existingFriendship.getFriendshipStatus() == FriendshipStatusEnum.ACCEPTED) {
                throw new ApiException(ErrorCode.FRIENDSHIP_ALREADY_EXISTS);
            }
        }

        // Get addressee and check existence
        User addressee = this.userRepo.findById(addresseeId)
                .orElseThrow(() -> new ApiException(ErrorCode.USER_NOT_FOUND));

        // Create or reuse rejected friendship
        Friendship friendship = existingFriendship != null ? existingFriendship : new Friendship();
        friendship.setRequester(currentUser);
        friendship.setAddressee(addressee);
        friendship.setFriendshipStatus(FriendshipStatusEnum.PENDING);

        this.friendshipRepo.save(friendship);

        // Notification
        ActorEventDTO actor = ActorEventDTO.builder()
                .id(currentUser.getId())
                .fullName(currentUser.getFullName())
                .avatar(currentUser.getAvatar())
                .username(currentUser.getUsername())
                .build();

        publisher.publishEvent(new FriendRequestSentEvent(actor, addresseeId));

    }

    @Override
    public void unsendFriendRequest(UUID addresseeId) {
        // Get current UserId
        UUID currUserId = this.securityUtil.getCurrentUserId();

        // Get addressee and check existence
        Friendship friendship = this.friendshipRepo.findByRequesterIdAndAddresseeId(currUserId, addresseeId)
                .orElseThrow(() -> new ApiException(ErrorCode.FRIENDSHIP_NOT_FOUND));

        // Check friendship status
        if (friendship.getFriendshipStatus() != FriendshipStatusEnum.PENDING)
            throw new ApiException(ErrorCode.FRIENDSHIP_NOT_PENDING);

        // Remove
        this.friendshipRepo.delete(friendship);
    }

    @Override
    public void acceptFriendRequest(UUID requesterId) {

        // Get current UserId
        UUID currUserId = this.securityUtil.getCurrentUserId();
        User currentUser = this.userRepo.findById(currUserId)
                .orElseThrow(() -> new ApiException(ErrorCode.USER_NOT_FOUND));

        // Get addressee and check existence
        Friendship friendship = this.friendshipRepo.findByRequesterIdAndAddresseeId(requesterId, currUserId)
                .orElseThrow(() -> new ApiException(ErrorCode.FRIENDSHIP_NOT_FOUND));

        // Check friendship status
        if (friendship.getFriendshipStatus() != FriendshipStatusEnum.PENDING)
            throw new ApiException(ErrorCode.FRIENDSHIP_NOT_PENDING);

        // Update
        friendship.setFriendshipStatus(FriendshipStatusEnum.ACCEPTED);
        this.friendshipRepo.save(friendship);

        // Notification
        ActorEventDTO actor = ActorEventDTO.builder()
                .id(currentUser.getId())
                .fullName(currentUser.getFullName())
                .avatar(currentUser.getAvatar())
                .username(currentUser.getUsername())
                .build();

        publisher.publishEvent(new FriendRequestAcceptedEvent(actor, requesterId));

    }

    @Override
    public void rejectFriendRequest(UUID requesterId) {
        // Get current UserId
        UUID currUserId = this.securityUtil.getCurrentUserId();

        // Get addressee and check existence
        Friendship friendship = this.friendshipRepo.findByRequesterIdAndAddresseeId(requesterId, currUserId)
                .orElseThrow(() -> new ApiException(ErrorCode.FRIENDSHIP_NOT_FOUND));

        // Check friendship status
        if (friendship.getFriendshipStatus() != FriendshipStatusEnum.PENDING)
            throw new ApiException(ErrorCode.FRIENDSHIP_NOT_PENDING);

        // Update
        friendship.setFriendshipStatus(FriendshipStatusEnum.REJECTED);
        this.friendshipRepo.save(friendship);
    }

    public void removeFriend(UUID addresseeId) {
        // Get current UserId
        UUID currUserId = this.securityUtil.getCurrentUserId();

        // Get addressee and check existence
        Friendship friendship = this.friendshipRepo.findBetween(currUserId, addresseeId)
                .orElseThrow(() -> new ApiException(ErrorCode.FRIENDSHIP_NOT_FOUND));

        // Remove
        this.friendshipRepo.delete(friendship);
    }

    @Override
    public Page<FriendshipResDTO> findMyFriends(String username, String keyword, Pageable pageable) {
        UUID targetUserId;
        if (username != null && !username.trim().isEmpty()) {
            User targetUser = this.userRepo.findByUsername(username.trim())
                    .orElseThrow(() -> new ApiException(ErrorCode.USER_NOT_FOUND));
            targetUserId = targetUser.getId();
        } else {
            targetUserId = this.securityUtil.getCurrentUserId();
        }

        Page<Friendship> friendshipPage = (keyword == null || keyword.trim().isEmpty())
                ? this.friendshipRepo.findMyFriends(targetUserId, pageable)
                : this.friendshipRepo.findMyFriendsByKeyword(
                        targetUserId,
                        "%" + keyword.trim().toLowerCase() + "%",
                        pageable);

        List<FriendshipResDTO> friendshipList = friendshipPage.stream().map((item) -> {

            UserResponseDTO addressee = this.userMapper.convertToUserResponseDTO(item.getAddressee());
            UserResponseDTO requester = this.userMapper.convertToUserResponseDTO(item.getRequester());

            return FriendshipResDTO.builder()
                    .id(item.getId())
                    .addressee(addressee)
                    .requester(requester)
                    .friendshipStatus(item.getFriendshipStatus())
                    .build();

        }).toList();

        return new PageImpl<>(friendshipList, pageable, friendshipPage.getTotalElements());
    }
}
