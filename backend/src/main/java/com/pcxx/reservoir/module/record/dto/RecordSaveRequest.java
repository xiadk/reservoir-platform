package com.pcxx.reservoir.module.record.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDate;
import java.util.Map;

/**
 * 新增/编辑记录请求
 */
@Data
public class RecordSaveRequest {
    @NotNull(message = "水库ID不能为空")
    private Long reservoirId;

    @NotBlank(message = "数据类别不能为空")
    private String category;

    @NotNull(message = "采样日期不能为空")
    private LocalDate sampleDate;

    private String period;
    private String basin;
    private String site;
    private Integer seq;

    /** 品类专有字段 */
    private Map<String, Object> payload;
}
