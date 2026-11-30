package com.bunary.vocab.collection.dto.response;


import com.bunary.vocab.user.dto.response.UserResponseDTO;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CollectionResDTO {
    private Long id;
    private String name;
    private UserResponseDTO user;
}
