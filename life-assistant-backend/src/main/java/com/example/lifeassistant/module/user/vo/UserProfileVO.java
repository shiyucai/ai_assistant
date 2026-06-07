package com.example.lifeassistant.module.user.vo;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class UserProfileVO {

    private Long id;
    private String username;
    private String nickname;
    private String mobile;
    private String email;
    private String avatarUrl;
}
