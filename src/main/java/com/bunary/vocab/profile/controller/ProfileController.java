package com.bunary.vocab.profile.controller;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.bunary.vocab.common.dto.SuccessReponseDTO;
import com.bunary.vocab.profile.dto.request.ProfileReqDTO;
import com.bunary.vocab.profile.service.IProfileSvc;
import com.bunary.vocab.profile.dto.response.ProfileResDTO;

import lombok.AllArgsConstructor;

@RestController
@AllArgsConstructor
@RequestMapping("/api/v1")
public class ProfileController {
        private final IProfileSvc profileSvc;

        @PutMapping(value = "/profiles", consumes = MediaType.APPLICATION_JSON_VALUE)
        public ResponseEntity<?> updateProfileJson(@RequestBody ProfileReqDTO profileReqDTO) throws Exception {
                ProfileResDTO result = this.profileSvc.update(profileReqDTO);

                return ResponseEntity.ok()
                                .body(SuccessReponseDTO.builder()
                                                .statusCode(200)
                                                .message("Successfully")
                                                .data(result)
                                                .build());
        }

        @PutMapping(value = "/profiles", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
        public ResponseEntity<?> updateProfileMultipart(
                        @ModelAttribute ProfileReqDTO profileReqDTO,
                        @RequestParam(value = "bannerFile", required = false) MultipartFile bannerFile)
                        throws Exception {
                ProfileResDTO result = this.profileSvc.update(profileReqDTO, bannerFile);

                return ResponseEntity.ok()
                                .body(SuccessReponseDTO.builder()
                                                .statusCode(200)
                                                .message("Successfully")
                                                .data(result)
                                                .build());
        }
}
