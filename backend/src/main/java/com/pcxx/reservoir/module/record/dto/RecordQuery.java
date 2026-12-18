package com.pcxx.reservoir.module.record.dto;

import lombok.Data;

/**
 * 记录筛选条件：列表查询与导出共用，保证所见即所得
 */
@Data
public class RecordQuery {
    private Long reservoirId;
    private String category;
    private Integer year;
    private String period;
    private String site;
    /** 关键词：在 payload_json 上模糊匹配 */
    private String keyword;
    private Integer page = 1;
    private Integer size = 20;
}
