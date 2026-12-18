package com.pcxx.reservoir.module.record.meta;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

/**
 * 数据类别元数据
 */
@Data
@AllArgsConstructor
public class CategoryMeta {
    private String id;
    private String label;
    private List<ColumnMeta> columns;
}
