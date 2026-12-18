package com.pcxx.reservoir.module.reservoir.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 水库主数据实体
 */
@Data
@TableName("reservoir")
public class Reservoir {
    private Long id;
    private String code;
    private String name;
    private String basin;
    private String district;

    @TableField("created_at")
    private LocalDateTime createdAt;
}
