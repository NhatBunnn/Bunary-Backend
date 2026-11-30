package com.bunary.vocab.chat.dto.response;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ChatWindowStatusResponseDTO {
    private Long id;
    private String type;
    private String receiverId;
    private boolean isOpen;
}
