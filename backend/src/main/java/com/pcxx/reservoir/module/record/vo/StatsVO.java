package com.pcxx.reservoir.module.record.vo;

import lombok.Data;

/**
 * 筛选结果统计概览
 */
@Data
public class StatsVO {
    private long recordCount;
    private long siteCount;
    private long yearMin;
    private long yearMax;
    /** 生物类的总数量/总生物量合计 */
    private double totalCount;
    private double totalBiomass;
}
