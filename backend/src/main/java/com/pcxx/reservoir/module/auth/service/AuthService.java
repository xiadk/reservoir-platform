package com.pcxx.reservoir.module.auth.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.pcxx.reservoir.common.BusinessException;
import com.pcxx.reservoir.common.ResultCode;
import com.pcxx.reservoir.module.auth.dto.LoginRequest;
import com.pcxx.reservoir.module.auth.dto.RegisterRequest;
import com.pcxx.reservoir.module.auth.entity.SysUser;
import com.pcxx.reservoir.module.auth.mapper.SysUserMapper;
import com.pcxx.reservoir.module.auth.vo.LoginVO;
import com.pcxx.reservoir.module.auth.vo.UserVO;
import com.pcxx.reservoir.security.JwtTokenProvider;
import com.pcxx.reservoir.security.LoginUser;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 认证服务：注册 / 登录 / 当前用户 / UserDetailsService
 */
@Service
@RequiredArgsConstructor
public class AuthService implements UserDetailsService {

    private final SysUserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider tokenProvider;

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        SysUser user = userMapper.selectOne(new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, username));
        if (user == null) throw new UsernameNotFoundException("用户不存在: " + username);
        return new LoginUser(user);
    }

    @Transactional
    public void register(RegisterRequest req) {
        Long exists = userMapper.selectCount(new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, req.getUsername()));
        if (exists != null && exists > 0) throw new BusinessException(ResultCode.CONFLICT.getCode(), "用户名已存在");
        SysUser user = new SysUser();
        user.setUsername(req.getUsername());
        user.setPassword(passwordEncoder.encode(req.getPassword()));
        user.setRole("USER");
        user.setEnabled(true);
        userMapper.insert(user);
    }

    public LoginVO login(LoginRequest req) {
        // 直接校验密码，避免注入 AuthenticationManager 造成的 Bean 循环依赖
        LoginUser loginUser = (LoginUser) loadUserByUsername(req.getUsername());
        SysUser u = loginUser.getUser();
        if (!Boolean.TRUE.equals(u.getEnabled())) {
            throw new BusinessException(ResultCode.FORBIDDEN.getCode(), "账号已被禁用");
        }
        if (!passwordEncoder.matches(req.getPassword(), u.getPassword())) {
            throw new BusinessException(ResultCode.UNAUTHORIZED.getCode(), "用户名或密码错误");
        }
        String token = tokenProvider.createToken(u.getUsername(), u.getRole());
        return new LoginVO(token, u.getUsername(), u.getRole());
    }

    public UserVO currentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof LoginUser)) {
            throw new BusinessException(ResultCode.UNAUTHORIZED);
        }
        SysUser u = ((LoginUser) auth.getPrincipal()).getUser();
        UserVO vo = new UserVO();
        vo.setId(u.getId());
        vo.setUsername(u.getUsername());
        vo.setRole(u.getRole());
        return vo;
    }
}
