package com.example.lifeassistant.module.user.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.example.lifeassistant.module.user.dto.LoginRequest;
import com.example.lifeassistant.module.user.dto.RegisterRequest;
import com.example.lifeassistant.module.user.entity.User;
import com.example.lifeassistant.module.user.vo.AuthVO;
import com.example.lifeassistant.module.user.vo.UserProfileVO;

public interface UserService extends IService<User> {

    AuthVO register(RegisterRequest request);

    AuthVO login(LoginRequest request);

    UserProfileVO profile();
}
