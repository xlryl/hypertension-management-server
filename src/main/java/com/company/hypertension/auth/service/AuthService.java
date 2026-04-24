package com.company.hypertension.auth.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.company.hypertension.auth.dto.AuthResponse;
import com.company.hypertension.auth.dto.LoginRequest;
import com.company.hypertension.auth.dto.RegisterRequest;
import com.company.hypertension.auth.dto.UserInfoResponse;
import com.company.hypertension.auth.entity.SysUser;
import com.company.hypertension.auth.mapper.SysUserMapper;
import com.company.hypertension.common.BusinessException;
import com.company.hypertension.security.JwtTokenProvider;
import com.company.hypertension.security.RequestPacketContext;
import com.company.hypertension.security.SessionKeyRegistry;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
public class AuthService {

    private final SysUserMapper sysUserMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;
    private final SessionKeyRegistry sessionKeyRegistry;

    public AuthService(SysUserMapper sysUserMapper,
                       PasswordEncoder passwordEncoder,
                       JwtTokenProvider jwtTokenProvider,
                       SessionKeyRegistry sessionKeyRegistry) {
        this.sysUserMapper = sysUserMapper;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenProvider = jwtTokenProvider;
        this.sessionKeyRegistry = sessionKeyRegistry;
    }

    public AuthResponse register(RegisterRequest request) {
        SysUser existingUser = getByUsername(request.getUsername());
        if (existingUser != null) {
            throw new BusinessException(400, "用户名已存在");
        }

        SysUser user = new SysUser();
        user.setUsername(request.getUsername().trim());
        user.setDisplayName(request.getDisplayName().trim());
        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        user.setStatus(1);
        user.setCreatedAt(LocalDateTime.now());
        user.setUpdatedAt(LocalDateTime.now());
        sysUserMapper.insert(user);

        return buildAuthResponse(user);
    }

    public AuthResponse login(LoginRequest request) {
        SysUser user = getByUsername(request.getUsername());
        if (user == null || !passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            throw new BusinessException(400, "用户名或密码错误");
        }
        if (user.getStatus() == null || user.getStatus() != 1) {
            throw new BusinessException(403, "当前账号已停用");
        }

        user.setLastLoginTime(LocalDateTime.now());
        sysUserMapper.updateById(user);

        return buildAuthResponse(user);
    }

    public UserInfoResponse me(Long userId) {
        SysUser user = sysUserMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(404, "用户不存在");
        }
        return toUserInfo(user);
    }

    private AuthResponse buildAuthResponse(SysUser user) {
        String token = jwtTokenProvider.generateToken(user.getId(), user.getUsername());
        String sessionKey = RequestPacketContext.getSessionKey();
        if (sessionKey != null && !sessionKey.isBlank()) {
            sessionKeyRegistry.bind(token, sessionKey);
        }
        AuthResponse response = new AuthResponse();
        response.setToken(token);
        response.setTokenType("Bearer");
        response.setExpiresIn(jwtTokenProvider.getExpireSeconds());
        response.setUser(toUserInfo(user));
        return response;
    }

    private UserInfoResponse toUserInfo(SysUser user) {
        return new UserInfoResponse(user.getId(), user.getUsername(), user.getDisplayName());
    }

    private SysUser getByUsername(String username) {
        return sysUserMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, username)
                .last("limit 1"));
    }
}
