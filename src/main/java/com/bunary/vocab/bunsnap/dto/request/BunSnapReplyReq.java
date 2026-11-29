package com.bunary.vocab.bunsnap.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class BunSnapReplyReq {
    @NotBlank(message = "Nội dung phản hồi không được để trống")
    @Size(max = 400, message = "Phản hồi tối đa 400 ký tự")
    private String content;
}
