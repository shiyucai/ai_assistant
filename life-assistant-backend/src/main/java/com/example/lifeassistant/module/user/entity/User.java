package com.example.lifeassistant.module.user.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.example.lifeassistant.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("`user`")
public class User extends BaseEntity {

    private String username;
    private String passwordHash;
    private String nickname;
    private String mobile;
    private String email;
    private String avatarUrl;
    private Integer status;
}
