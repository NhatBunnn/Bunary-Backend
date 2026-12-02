package com.bunary.vocab.chat.dto.request;

import java.util.List;

import jakarta.validation.constraints.NotEmpty;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AddGroupMembersRequestDTO {

    @NotEmpty(message = "Vui lòng chọn ít nhất 1 thành viên")
    private List<String> memberIds;
}
