package com.pcxx.reservoir.module.auth.dto;

import lombok.Data;

/** 管理员修改账号请求：密码和启用状态均为可选 */
@Data
public class UserUpdateRequest {
    /** 新密码，留空表示不修改 */
    private String password;
    /** 是否启用，null 表示不修改 */
    private Boolean enabled;
    /** 角色，留空表示不修改 */
    private String role;
}
