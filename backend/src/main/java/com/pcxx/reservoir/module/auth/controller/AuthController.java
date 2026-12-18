package com.pcxx.reservoir.module.auth.controller;

import com.pcxx.reservoir.common.Result;
import com.pcxx.reservoir.module.auth.dto.LoginRequest;
import com.pcxx.reservoir.module.auth.dto.RegisterRequest;
import com.pcxx.reservoir.module.auth.service.AuthService;
import com.pcxx.reservoir.module.auth.vo.LoginVO;
import com.pcxx.reservoir.module.auth.vo.UserVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@Tag(name = "认证")
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @Operation(summary = "注册（生产可关闭）")
    @PostMapping("/register")
    public Result<Void> register(@Valid @RequestBody RegisterRequest req) {
        authService.register(req);
        return Result.ok();
    }

    @Operation(summary = "登录，返回 JWT")
    @PostMapping("/login")
    public Result<LoginVO> login(@Valid @RequestBody LoginRequest req) {
        return Result.ok(authService.login(req));
    }

    @Operation(summary = "当前用户")
    @GetMapping("/me")
    public Result<UserVO> me() {
        return Result.ok(authService.currentUser());
    }
}
