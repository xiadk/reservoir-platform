package com.pcxx.reservoir.module.record.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 调查记录实体
 * payloadJson 存储品类专有字段，结构由 category 决定
 */
@Data
@TableName("survey_record")
public class SurveyRecord {
    private Long id;

    @TableField("reservoir_id")
    private Long reservoirId;

    private String category;

    @TableField("sample_date")
    private LocalDate sampleDate;

    private Integer year;
    private String period;
    private String basin;
    private String site;

    @TableField("seq_no")
    private Integer seqNo;

    @TableField("payload_json")
    private String payloadJson;

    @TableField("created_by")
    private Long createdBy;

    @TableField("created_at")
    private LocalDateTime createdAt;

    @TableField("updated_at")
    private LocalDateTime updatedAt;
}
