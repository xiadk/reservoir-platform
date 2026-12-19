package com.pcxx.reservoir.module.record.controller;

import com.alibaba.excel.EasyExcel;
import com.alibaba.excel.read.listener.PageReadListener;
import com.pcxx.reservoir.common.BusinessException;
import com.pcxx.reservoir.common.PageResult;
import com.pcxx.reservoir.common.Result;
import com.pcxx.reservoir.common.ResultCode;
import com.pcxx.reservoir.module.record.dto.RecordQuery;
import com.pcxx.reservoir.module.record.dto.RecordSaveRequest;
import com.pcxx.reservoir.module.record.meta.CategoryMeta;
import com.pcxx.reservoir.module.record.service.RecordService;
import com.pcxx.reservoir.module.record.service.SmartImportService;
import com.pcxx.reservoir.module.record.vo.ImportResultVO;
import com.pcxx.reservoir.module.record.vo.RecordVO;
import com.pcxx.reservoir.module.record.vo.StatsVO;
import com.pcxx.reservoir.util.ExcelUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;

@Tag(name = "调查记录")
@RestController
@RequestMapping("/api/records")
@RequiredArgsConstructor
public class RecordController {

    private final RecordService recordService;
    private final ExcelUtil excelUtil;
    private final SmartImportService smartImportService;

    @Operation(summary = "分页筛选记录")
    @GetMapping
    public Result<PageResult<RecordVO>> list(RecordQuery q) {
        return Result.ok(recordService.page(q));
    }

    @Operation(summary = "当前筛选的统计概览")
    @GetMapping("/stats")
    public Result<StatsVO> stats(RecordQuery q) {
        return Result.ok(recordService.stats(q));
    }

    @Operation(summary = "新增记录（ADMIN）")
    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public Result<Long> create(@Valid @RequestBody RecordSaveRequest req) {
        return Result.ok(recordService.create(req));
    }

    @Operation(summary = "修改记录（ADMIN）")
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody RecordSaveRequest req) {
        recordService.update(id, req);
        return Result.ok();
    }

    @Operation(summary = "删除记录（ADMIN）")
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<Void> delete(@PathVariable Long id) {
        recordService.delete(id);
        return Result.ok();
    }

    @Operation(summary = "按当前筛选导出 Excel")
    @GetMapping("/export")
    public void export(RecordQuery q, HttpServletResponse response) {
        CategoryMeta meta = recordService.columns(q.getCategory());
        List<RecordVO> rows = recordService.listAll(q);
        String filename = "水库数据_" + meta.getLabel() + "_" + LocalDate.now() + ".xlsx";
        try {
            response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            response.setCharacterEncoding("utf-8");
            response.setHeader(HttpHeaders.CONTENT_DISPOSITION,
                    "attachment; filename*=UTF-8''" + URLEncoder.encode(filename, StandardCharsets.UTF_8));
            excelUtil.export(response.getOutputStream(), meta, rows);
        } catch (Exception e) {
            throw new BusinessException("导出失败: " + e.getMessage());
        }
    }

    @Operation(summary = "Excel 批量导入（ADMIN，暂支持按类别导入 JSON 载荷列）")
    @PostMapping("/import")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<Integer> importExcel(@RequestParam("file") MultipartFile file,
                                       @RequestParam("reservoirId") Long reservoirId,
                                       @RequestParam("category") String category) {
        if (file.isEmpty()) throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "文件为空");
        CategoryMeta meta = recordService.columns(category);
        Set<String> allowedKeys = new HashSet<>(meta.getColumns().stream().map(c -> c.getKey()).toList());
        AtomicInteger count = new AtomicInteger();

        try (var in = file.getInputStream()) {
            EasyExcel.read(in, new PageReadListener<Map<Integer, String>>(dataList -> {
                for (Map<Integer, String> row : dataList) {
                    RecordSaveRequest req = new RecordSaveRequest();
                    req.setReservoirId(reservoirId);
                    req.setCategory(category);
                    Map<String, Object> payload = new LinkedHashMap<>();
                    // 第一行作为表头映射；这里简化：按列序号对应元数据顺序
                    int i = 0;
                    for (Map.Entry<Integer, String> e : row.entrySet()) {
                        if (e.getKey() == null || e.getKey() >= meta.getColumns().size()) continue;
                        String key = meta.getColumns().get(e.getKey()).getKey();
                        String value = e.getValue();
                        if (!allowedKeys.contains(key) || value == null || value.isBlank()) continue;
                        switch (key) {
                            case "sampleDate" -> {
                                try { req.setSampleDate(LocalDate.parse(value.trim())); }
                                catch (Exception ex) { req.setSampleDate(LocalDate.now()); }
                            }
                            case "period" -> req.setPeriod(value.trim());
                            case "basin" -> req.setBasin(value.trim());
                            case "site" -> req.setSite(value.trim());
                            case "seq" -> { try { req.setSeq(Integer.parseInt(value.trim())); } catch (Exception ignored) {} }
                            default -> { i++; payload.put(key, value.trim()); }
                        }
                    }
                    if (req.getSampleDate() == null) req.setSampleDate(LocalDate.now());
                    req.setPayload(payload);
                    recordService.create(req);
                    count.incrementAndGet();
                }
            })).sheet().doRead();
        } catch (Exception e) {
            throw new BusinessException("导入失败: " + e.getMessage());
        }
        return Result.ok(count.get());
    }

    @Operation(summary = "智能导入调查表（ADMIN，自动识别重复表头/日期序列号/点位）")
    @PostMapping("/import-smart")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<ImportResultVO> importSmart(@RequestParam("file") MultipartFile file,
                                              @RequestParam(value = "category", required = false) String category) {
        return Result.ok(smartImportService.importSurvey(file, category));
    }
}
