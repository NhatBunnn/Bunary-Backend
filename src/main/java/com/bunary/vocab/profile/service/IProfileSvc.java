package com.bunary.vocab.profile.service;

import org.springframework.web.multipart.MultipartFile;

import com.bunary.vocab.profile.dto.request.ProfileReqDTO;
import com.bunary.vocab.profile.dto.response.ProfileResDTO;

public interface IProfileSvc {
    ProfileResDTO update(ProfileReqDTO profileReqDTO);

    ProfileResDTO update(ProfileReqDTO profileReqDTO, MultipartFile bannerFile);
}
