package com.pcxx.reservoir.config;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.pcxx.reservoir.module.auth.entity.SysUser;
import com.pcxx.reservoir.module.auth.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * 启动时初始化默认账号（幂等）：admin / ADMIN，demo / USER
 * 生产密码可通过环境变量 APP_ADMIN_PASSWORD / APP_DEMO_PASSWORD 覆盖
 */
@Component
@RequiredArgsConstructor
public class DataInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final SysUserMapper userMapper;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(ApplicationArguments args) {
        createIfAbsent("admin", "ADMIN", System.getenv().getOrDefault("APP_ADMIN_PASSWORD", "Admin@123456"));
        createIfAbsent("demo", "USER", System.getenv().getOrDefault("APP_DEMO_PASSWORD", "Demo@123456"));
    }

    private void createIfAbsent(String username, String role, String rawPassword) {
        Long count = userMapper.selectCount(new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, username));
        if (count != null && count > 0) return;
        SysUser user = new SysUser();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(rawPassword));
        user.setRole(role);
        user.setEnabled(true);
        userMapper.insert(user);
        log.info("已创建默认账号: {} / {} (role={}) —— 生产环境请立即修改密码", username, rawPassword, role);
    }
}
