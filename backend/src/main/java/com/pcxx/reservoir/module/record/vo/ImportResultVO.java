package com.pcxx.reservoir.module.record.vo;

import lombok.Data;
import java.util.ArrayList;
import java.util.List;

/** 智能导入结果 */
@Data
public class ImportResultVO {
    /** 成功导入记录数 */
    private int imported;
    /** 跳过的行数（表头/空行等） */
    private int skipped;
    /** 未能匹配到水库的点位 */
    private List<String> unmatchedSites = new ArrayList<>();
    /** 识别到的数据类别 */
    private String category;
    /** 识别到的水期 */
    private String period;
    /** 涉及的水库数量 */
    private int reservoirCount;
}
