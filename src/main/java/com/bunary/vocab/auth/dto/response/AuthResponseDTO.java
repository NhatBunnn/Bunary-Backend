package com.bunary.vocab.auth.dto.response;


import com.bunary.vocab.user.dto.response.UserResponseDTO;
import org.springframework.http.ResponseCookie;

import com.bunary.vocab.user.model.User;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@JsonInclude(JsonInclude.Include.NON_NULL)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class AuthResponseDTO {

    @JsonProperty("user")
    private UserResponseDTO user;

    @JsonIgnore
    private String refreshToken;

    private String accessToken;

    @JsonIgnore
    private ResponseCookie responseCookie;
}
