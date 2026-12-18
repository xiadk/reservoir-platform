package com.pcxx.reservoir.module.auth.vo;

import lombok.Data;

@Data
public class UserVO {
    private Long id;
    private String username;
    private String role;
    private Boolean enabled;
}
