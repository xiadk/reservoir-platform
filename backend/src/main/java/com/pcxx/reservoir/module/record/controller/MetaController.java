package com.pcxx.reservoir.module.record.controller;

import com.pcxx.reservoir.common.Result;
import com.pcxx.reservoir.module.record.meta.CategoryMeta;
import com.pcxx.reservoir.module.record.meta.CategoryRegistry;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "元数据")
@RestController
@RequestMapping("/api/meta")
@RequiredArgsConstructor
public class MetaController {

    private final CategoryRegistry categoryRegistry;

    @Operation(summary = "六类数据的列定义（前端表格与Excel表头单一数据源）")
    @GetMapping("/categories")
    public Result<List<CategoryMeta>> categories() {
        return Result.ok(categoryRegistry.all());
    }
}
