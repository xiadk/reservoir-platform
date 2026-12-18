package com.pcxx.reservoir.module.auth.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.pcxx.reservoir.common.BusinessException;
import com.pcxx.reservoir.common.ResultCode;
import com.pcxx.reservoir.module.auth.dto.LoginRequest;
import com.pcxx.reservoir.module.auth.dto.RegisterRequest;
import com.pcxx.reservoir.module.auth.dto.ChangePasswordRequest;
import com.pcxx.reservoir.module.auth.dto.UserCreateRequest;
import com.pcxx.reservoir.module.auth.dto.UserUpdateRequest;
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

import java.util.List;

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
        SysUser u = currentSysUser();
        return toVO(u);
    }

    private SysUser currentSysUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof LoginUser lu)) {
            throw new BusinessException(ResultCode.UNAUTHORIZED);
        }
        return lu.getUser();
    }

    private UserVO toVO(SysUser u) {
        UserVO vo = new UserVO();
        vo.setId(u.getId());
        vo.setUsername(u.getUsername());
        vo.setRole(u.getRole());
        vo.setEnabled(u.getEnabled());
        return vo;
    }

    /** 当前用户修改自己的密码：需校验旧密码 */
    @Transactional
    public void changePassword(ChangePasswordRequest req) {
        SysUser u = currentSysUser();
        SysUser fresh = userMapper.selectById(u.getId());
        if (fresh == null) throw new BusinessException(ResultCode.UNAUTHORIZED);
        if (!passwordEncoder.matches(req.getOldPassword(), fresh.getPassword())) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "原密码不正确");
        }
        fresh.setPassword(passwordEncoder.encode(req.getNewPassword()));
        userMapper.updateById(fresh);
    }

    /* ==================== 管理员：账号管理 ==================== */

    public List<UserVO> listUsers() {
        return userMapper.selectList(new LambdaQueryWrapper<SysUser>().orderByAsc(SysUser::getId))
                .stream().map(this::toVO).toList();
    }

    @Transactional
    public UserVO createUser(UserCreateRequest req) {
        Long exists = userMapper.selectCount(new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, req.getUsername()));
        if (exists != null && exists > 0) throw new BusinessException(ResultCode.CONFLICT.getCode(), "用户名已存在");
        SysUser user = new SysUser();
        user.setUsername(req.getUsername());
        user.setPassword(passwordEncoder.encode(req.getPassword()));
        String role = ("ADMIN".equalsIgnoreCase(req.getRole()) ? "ADMIN" : "USER");
        user.setRole(role);
        user.setEnabled(true);
        userMapper.insert(user);
        return toVO(user);
    }

    @Transactional
    public void updateUser(Long id, UserUpdateRequest req) {
        SysUser user = userMapper.selectById(id);
        if (user == null) throw new BusinessException(ResultCode.NOT_FOUND);
        if (org.springframework.util.StringUtils.hasText(req.getPassword())) {
            if (req.getPassword().length() < 6) throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "密码长度至少 6 位");
            user.setPassword(passwordEncoder.encode(req.getPassword()));
        }
        if (req.getEnabled() != null) user.setEnabled(req.getEnabled());
        if (org.springframework.util.StringUtils.hasText(req.getRole())) {
            user.setRole("ADMIN".equalsIgnoreCase(req.getRole()) ? "ADMIN" : "USER");
        }
        userMapper.updateById(user);
    }

    @Transactional
    public void deleteUser(Long id) {
        SysUser target = userMapper.selectById(id);
        if (target == null) throw new BusinessException(ResultCode.NOT_FOUND);
        // 不允许删除当前登录账号，避免把自己锁在外面
        SysUser me = currentSysUser();
        if (me.getId().equals(id)) throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "不能删除当前登录的账号");
        userMapper.deleteById(id);
    }
}
