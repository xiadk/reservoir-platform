package com.pcxx.reservoir.module.auth.controller;

import com.pcxx.reservoir.common.Result;
import com.pcxx.reservoir.module.auth.dto.LoginRequest;
import com.pcxx.reservoir.module.auth.dto.RegisterRequest;
import com.pcxx.reservoir.module.auth.dto.ChangePasswordRequest;
import com.pcxx.reservoir.module.auth.dto.UserCreateRequest;
import com.pcxx.reservoir.module.auth.dto.UserUpdateRequest;
import com.pcxx.reservoir.module.auth.service.AuthService;
import com.pcxx.reservoir.module.auth.vo.LoginVO;
import com.pcxx.reservoir.module.auth.vo.UserVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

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

    @Operation(summary = "修改当前用户密码")
    @PostMapping("/change-password")
    public Result<Void> changePassword(@Valid @RequestBody ChangePasswordRequest req) {
        authService.changePassword(req);
        return Result.ok();
    }

    /* ==================== 管理员：账号管理 ==================== */

    @Operation(summary = "用户列表（ADMIN）")
    @GetMapping("/users")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<List<UserVO>> users() {
        return Result.ok(authService.listUsers());
    }

    @Operation(summary = "开通账号（ADMIN）")
    @PostMapping("/users")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<UserVO> createUser(@Valid @RequestBody UserCreateRequest req) {
        return Result.ok(authService.createUser(req));
    }

    @Operation(summary = "修改账号密码/状态/角色（ADMIN）")
    @PutMapping("/users/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<Void> updateUser(@PathVariable Long id, @RequestBody UserUpdateRequest req) {
        authService.updateUser(id, req);
        return Result.ok();
    }

    @Operation(summary = "删除账号（ADMIN）")
    @DeleteMapping("/users/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<Void> deleteUser(@PathVariable Long id) {
        authService.deleteUser(id);
        return Result.ok();
    }
}
