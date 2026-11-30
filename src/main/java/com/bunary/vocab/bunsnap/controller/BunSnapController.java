package com.bunary.vocab.bunsnap.controller;

import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.bunary.vocab.bunsnap.dto.request.BunSnapReactReq;
import com.bunary.vocab.bunsnap.dto.request.BunSnapReplyReq;
import com.bunary.vocab.bunsnap.dto.response.BunSnapFriendDTO;
import com.bunary.vocab.bunsnap.dto.response.BunSnapResDTO;
import com.bunary.vocab.bunsnap.service.BunSnapService;
import com.bunary.vocab.common.dto.SuccessReponseDTO;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/bunsnap")
@RequiredArgsConstructor
public class BunSnapController {

    private final BunSnapService bunSnapService;

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<SuccessReponseDTO<BunSnapResDTO>> createSnap(
            @RequestParam("image") MultipartFile image,
            @RequestParam(value = "caption", required = false) String caption,
            @RequestParam(value = "tag", required = false) String tag) {
        BunSnapResDTO data = bunSnapService.createSnap(image, caption, tag);
        return ResponseEntity.status(201).body(
                SuccessReponseDTO.<BunSnapResDTO>builder()
                        .statusCode(201)
                        .message("Đăng BunSnap thành công")
                        .data(data)
                        .build());
    }

    @GetMapping("/feed")
    public ResponseEntity<SuccessReponseDTO<Page<BunSnapResDTO>>> getFeed(
            @RequestParam(value = "friendId", required = false) UUID friendId,
            @RequestParam(value = "page", defaultValue = "0") int page,
            @RequestParam(value = "size", defaultValue = "20") int size) {
        Page<BunSnapResDTO> data = bunSnapService.getFeed(friendId, PageRequest.of(page, Math.min(size, 50)));
        return ResponseEntity.ok(
                SuccessReponseDTO.<Page<BunSnapResDTO>>builder()
                        .statusCode(200)
                        .message("Successfully")
                        .data(data)
                        .build());
    }

    @GetMapping("/friends")
    public ResponseEntity<SuccessReponseDTO<List<BunSnapFriendDTO>>> getFriends() {
        List<BunSnapFriendDTO> data = bunSnapService.getFriends();
        return ResponseEntity.ok(
                SuccessReponseDTO.<List<BunSnapFriendDTO>>builder()
                        .statusCode(200)
                        .message("Successfully")
                        .data(data)
                        .build());
    }

    @PostMapping("/{id}/react")
    public ResponseEntity<SuccessReponseDTO<BunSnapResDTO>> reactToSnap(
            @PathVariable Long id,
            @Valid @RequestBody BunSnapReactReq req) {
        BunSnapResDTO data = bunSnapService.reactToSnap(id, req.getEmoji());
        return ResponseEntity.ok(
                SuccessReponseDTO.<BunSnapResDTO>builder()
                        .statusCode(200)
                        .message("Successfully")
                        .data(data)
                        .build());
    }

    @PostMapping("/{id}/reply")
    public ResponseEntity<SuccessReponseDTO<BunSnapResDTO>> replyToSnap(
            @PathVariable Long id,
            @Valid @RequestBody BunSnapReplyReq req) {
        BunSnapResDTO data = bunSnapService.replyToSnap(id, req.getContent());
        return ResponseEntity.ok(
                SuccessReponseDTO.<BunSnapResDTO>builder()
                        .statusCode(200)
                        .message("Successfully")
                        .data(data)
                        .build());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<SuccessReponseDTO<Void>> deleteSnap(@PathVariable Long id) {
        bunSnapService.deleteSnap(id);
        return ResponseEntity.ok(
                SuccessReponseDTO.<Void>builder()
                        .statusCode(200)
                        .message("Đã xóa BunSnap")
                        .build());
    }
}
