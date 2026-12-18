package com.pcxx.reservoir.module.record.meta;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 列定义：前后端共享的列元数据
 */
@Data
@AllArgsConstructor
public class ColumnMeta {
    /** 字段名（JSON key） */
    private String key;
    /** 中文表头 */
    private String label;
    /** 类型：text / num / date / period */
    private String type;
}
