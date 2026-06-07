package com.example.lifeassistant.module.user.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.lifeassistant.auth.JwtUtil;
import com.example.lifeassistant.auth.LoginInterceptor;
import com.example.lifeassistant.auth.UserContext;
import com.example.lifeassistant.common.BusinessException;
import com.example.lifeassistant.common.ErrorCode;
import com.example.lifeassistant.module.user.dto.LoginRequest;
import com.example.lifeassistant.module.user.dto.RegisterRequest;
import com.example.lifeassistant.module.user.entity.User;
import com.example.lifeassistant.module.user.mapper.UserMapper;
import com.example.lifeassistant.module.user.service.UserService;
import com.example.lifeassistant.module.user.vo.AuthVO;
import com.example.lifeassistant.module.user.vo.UserProfileVO;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements UserService {

    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final StringRedisTemplate stringRedisTemplate;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AuthVO register(RegisterRequest request) {
        boolean exists = lambdaQuery().eq(User::getUsername, request.getUsername()).exists();
        if (exists) {
            throw new BusinessException(ErrorCode.CONFLICT, "用户名已存在");
        }
        User user = new User();
        user.setUsername(request.getUsername());
        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        user.setNickname(StringUtils.hasText(request.getNickname()) ? request.getNickname() : request.getUsername());
        user.setStatus(1);
        save(user);
        return buildAuthVO(user);
    }

    @Override
    public AuthVO login(LoginRequest request) {
        User user = lambdaQuery()
                .eq(User::getUsername, request.getUsername())
                .one();
        if (user == null || !passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "用户名或密码错误");
        }
        if (user.getStatus() == null || user.getStatus() != 1) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "账号已被禁用");
        }
        return buildAuthVO(user);
    }

    @Override
    public UserProfileVO profile() {
        User user = getById(UserContext.getUserId());
        if (user == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "用户不存在");
        }
        return toProfileVO(user);
    }

    private AuthVO buildAuthVO(User user) {
        JwtUtil.TokenInfo tokenInfo = jwtUtil.generateToken(user.getId(), user.getUsername());
        stringRedisTemplate.opsForValue().set(
                LoginInterceptor.TOKEN_KEY_PREFIX + tokenInfo.getTokenId(),
                String.valueOf(user.getId()),
                tokenInfo.getExpireSeconds(),
                TimeUnit.SECONDS
        );
        return AuthVO.builder()
                .token(tokenInfo.getToken())
                .expireAt(tokenInfo.getExpireAt())
                .user(toProfileVO(user))
                .build();
    }

    private UserProfileVO toProfileVO(User user) {
        return UserProfileVO.builder()
                .id(user.getId())
                .username(user.getUsername())
                .nickname(user.getNickname())
                .mobile(user.getMobile())
                .email(user.getEmail())
                .avatarUrl(user.getAvatarUrl())
                .build();
    }
}
