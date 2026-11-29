package com.bunary.vocab.bunsnap.dto.response;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BunSnapResDTO {
    private Long id;
    private UUID authorId;
    private String authorName;
    private String authorAvatar;
    private String imageUrl;
    private String caption;
    private String tag;
    private Instant createdAt;
    private Map<String, Long> reactions;
    private String myReaction;
    private List<CommentItem> comments;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class CommentItem {
        private Long id;
        private UUID userId;
        private String user;
        private String text;
        private Instant createdAt;
    }
}
