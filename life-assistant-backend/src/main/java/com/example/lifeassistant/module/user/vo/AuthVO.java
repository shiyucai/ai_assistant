package com.example.lifeassistant.module.user.vo;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class AuthVO {

    private String token;
    private Long expireAt;
    private UserProfileVO user;
}
