package com.pcxx.reservoir.module.reservoir.controller;

import com.pcxx.reservoir.common.Result;
import com.pcxx.reservoir.module.reservoir.dto.ReservoirSaveRequest;
import com.pcxx.reservoir.module.reservoir.service.ReservoirService;
import com.pcxx.reservoir.module.reservoir.vo.ReservoirVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "水库")
@RestController
@RequestMapping("/api/reservoirs")
@RequiredArgsConstructor
public class ReservoirController {

    private final ReservoirService reservoirService;

    @Operation(summary = "水库列表（含各类计数与年份跨度）")
    @GetMapping
    public Result<List<ReservoirVO>> list() {
        return Result.ok(reservoirService.listWithStats());
    }

    @Operation(summary = "新增水库（管理员）")
    @PostMapping
    public Result<ReservoirVO> create(@Valid @RequestBody ReservoirSaveRequest req) {
        return Result.ok(reservoirService.create(req));
    }

    @Operation(summary = "删除水库（管理员，需先清空其下调查记录）")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        reservoirService.delete(id);
        return Result.ok();
    }
}
