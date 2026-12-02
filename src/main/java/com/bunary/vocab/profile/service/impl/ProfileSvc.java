package com.bunary.vocab.profile.service.impl;

import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.bunary.vocab.media.service.AvatarMediaService;
import com.bunary.vocab.profile.dto.request.ProfileReqDTO;
import com.bunary.vocab.profile.dto.response.ProfileResDTO;
import com.bunary.vocab.profile.mapper.ProfileMapper;
import com.bunary.vocab.profile.model.Profile;
import com.bunary.vocab.profile.repository.ProfileRepo;
import com.bunary.vocab.profile.service.IProfileSvc;
import com.bunary.vocab.user.model.User;
import com.bunary.vocab.user.repository.UserRepository;
import com.bunary.vocab.security.SecurityUtil;

import lombok.AllArgsConstructor;

@Service
@AllArgsConstructor
public class ProfileSvc implements IProfileSvc {
    private final ProfileRepo profileRepo;
    private final UserRepository userRepo;
    private final ProfileMapper profileMapper;
    private final SecurityUtil securityUtil;
    private final AvatarMediaService avatarMediaService;

    @Override
    @Transactional
    public ProfileResDTO update(ProfileReqDTO profileReqDTO) {
        return update(profileReqDTO, null);
    }

    @Override
    @Transactional
    public ProfileResDTO update(ProfileReqDTO profileReqDTO, MultipartFile bannerFile) {
        UUID userId = securityUtil.getCurrentUserId();

        Profile profile = profileRepo.findByUserId(userId).orElseGet(() -> {
            User user = userRepo.findById(userId).orElse(null);
            return Profile.builder().user(user).build();
        });

        if (bannerFile != null && !bannerFile.isEmpty()) {
            this.avatarMediaService.replaceUserBanner(profile, userId, bannerFile);
        } else if (profileReqDTO != null && profileReqDTO.getBanner() != null) {
            profile.setBanner(profileReqDTO.getBanner());
        }

        if (profileReqDTO != null) {
            if (profileReqDTO.getTitle() != null)
                profile.setTitle(profileReqDTO.getTitle());
            if (profileReqDTO.getBio() != null)
                profile.setBio(profileReqDTO.getBio());
        }

        profileRepo.save(profile);

        return this.profileMapper.toResponseDto(profile);
    }
}
