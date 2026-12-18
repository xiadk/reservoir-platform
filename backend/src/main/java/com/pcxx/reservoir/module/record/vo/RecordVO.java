package com.pcxx.reservoir.module.record.vo;

import lombok.Data;

import java.util.Map;

/**
 * 记录返回：公共列 + 展开的品类字段
 */
@Data
public class RecordVO {
    private Long id;
    private Long reservoirId;
    private String reservoirName;
    private String category;
    private String sampleDate;
    private Integer year;
    private String period;
    private String basin;
    private String site;
    private Integer seq;
    /** 品类专有字段（已展开） */
    private Map<String, Object> fields;
}
