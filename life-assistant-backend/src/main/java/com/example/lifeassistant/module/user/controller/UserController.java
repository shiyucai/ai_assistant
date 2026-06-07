package com.example.lifeassistant.module.user.controller;

import com.example.lifeassistant.common.Result;
import com.example.lifeassistant.module.user.service.UserService;
import com.example.lifeassistant.module.user.vo.UserProfileVO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/user")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @GetMapping("/profile")
    public Result<UserProfileVO> profile() {
        return Result.success(userService.profile());
    }
}
