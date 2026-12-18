package com.pcxx.reservoir.module.reservoir.controller;

import com.pcxx.reservoir.common.Result;
import com.pcxx.reservoir.module.reservoir.service.ReservoirService;
import com.pcxx.reservoir.module.reservoir.vo.ReservoirVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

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
}
