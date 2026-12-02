package com.bunary.vocab.post.service.impl;

import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.bunary.vocab.code.ErrorCode;
import com.bunary.vocab.user.dto.response.UserResponseDTO;
import com.bunary.vocab.exception.ApiException;
import com.bunary.vocab.user.mapper.UserMapper;
import com.bunary.vocab.user.model.User;
import com.bunary.vocab.post.dto.request.PostReqDTO;
import com.bunary.vocab.post.dto.response.MediaResDTO;
import com.bunary.vocab.post.dto.response.PostResDTO;
import com.bunary.vocab.post.mapper.MediaMapper;
import com.bunary.vocab.post.mapper.PostMapper;
import com.bunary.vocab.post.model.Media;
import com.bunary.vocab.post.model.Post;
import com.bunary.vocab.post.model.enums.MediaTargetType;
import com.bunary.vocab.post.model.enums.PostVisibility;
import com.bunary.vocab.post.repository.MediaRepo;
import com.bunary.vocab.post.repository.PostRepo;
import com.bunary.vocab.post.service.IMediaSvc;
import com.bunary.vocab.post.service.IPostSvc;
import com.bunary.vocab.user.repository.UserRepository;
import com.bunary.vocab.security.SecurityUtil;

import lombok.AllArgsConstructor;

@Service
@AllArgsConstructor
public class PostSvc implements IPostSvc {
    // Repository
    private final PostRepo postRepo;
    private final MediaRepo mediaRepo;
    private final UserRepository userRepo;
    // Mapper
    private final PostMapper postMapper;
    private final MediaMapper mediaMapper;
    private final UserMapper userMapper;

    // Service
    private final IMediaSvc mediaSvc;

    // Util
    private final SecurityUtil securityUtil;

    @Override
    public PostResDTO create(PostReqDTO postReqDTO, List<MultipartFile> files) {
        // Get user
        UUID userId = this.securityUtil.getCurrentUserId();
        User user = this.userRepo.findById(userId)
                .orElseThrow(() -> new ApiException(ErrorCode.USER_NOT_FOUND));

        // Validate
        if (files != null && files.size() > 4) {
            throw new ApiException(ErrorCode.POST_MAX_3_IMAGES_EXCEEDED);
        }

        // Post
        Post post = this.postMapper.toEntity(postReqDTO);
        post.setUser(user);
        if (post.getVisibility() == null) {
            post.setVisibility(PostVisibility.PUBLIC);
        }
        this.postRepo.save(post);

        // Media
        List<Media> medias = List.of();
        if (files != null && !files.isEmpty()) {
            medias = this.mediaSvc.save(post.getId(), files);
            this.mediaRepo.saveAll(medias);
        }

        // Convert to DTO
        PostResDTO postResDTO = this.postMapper.toDto(post);
        List<MediaResDTO> mediaResDTOs = this.mediaMapper.toDtoList(medias);

        postResDTO.setMedias(mediaResDTOs);
        postResDTO.setUser(this.userMapper.convertToUserResponseDTO(user));

        return postResDTO;
    }

    private Page<PostResDTO> mapPostsWithMedias(Page<Post> posts, Pageable pageable) {
        List<Long> postIds = posts.getContent().stream().map(Post::getId).toList();
        if (postIds.isEmpty()) {
            return Page.empty(pageable);
        }

        List<Media> medias = this.mediaRepo
                .findByTargetTypeAndTargetIdIn(MediaTargetType.POST, postIds, Pageable.unpaged())
                .getContent();

        List<PostResDTO> postResDTOs = posts.getContent().stream().map(post -> {
            PostResDTO dto = this.postMapper.toDto(post);
            List<MediaResDTO> mediaResDTOsByPost = medias.stream()
                    .filter(media -> media.getTargetId() != null && media.getTargetId().equals(dto.getId()))
                    .map(this.mediaMapper::toDto)
                    .toList();
            dto.setMedias(mediaResDTOsByPost);
            if (post.getUser() != null) {
                dto.setUser(this.userMapper.convertToUserResponseDTO(post.getUser()));
            }
            return dto;
        }).toList();

        return new PageImpl<>(postResDTOs, pageable, posts.getTotalElements());
    }

    @Override
    public Page<PostResDTO> findAllByCurrentUser(Pageable pageable) {
        UUID userId = this.securityUtil.getCurrentUserId();
        Page<Post> posts = this.postRepo.findAllByCurrentUserId(userId, pageable);
        return mapPostsWithMedias(posts, pageable);
    }

    @Override
    public Page<PostResDTO> findAllByUsername(String username, Pageable pageable) {
        User targetUser = this.userRepo.findByUsername(username)
                .orElseThrow(() -> new ApiException(ErrorCode.USER_NOT_FOUND));
        UUID currentUserId = this.securityUtil.getCurrentUser().map(UUID::fromString).orElse(null);

        Page<Post> posts = targetUser.getId().equals(currentUserId)
                ? this.postRepo.findAllByCurrentUserId(targetUser.getId(), pageable)
                : this.postRepo.findByUserIdAndVisibilityIsPublic(targetUser.getId(), pageable);

        return mapPostsWithMedias(posts, pageable);
    }

    @Override
    public Page<PostResDTO> findAllPublic(Pageable pageable) {
        Page<Post> posts = this.postRepo.findAllPublic(pageable);
        return mapPostsWithMedias(posts, pageable);
    }
}
