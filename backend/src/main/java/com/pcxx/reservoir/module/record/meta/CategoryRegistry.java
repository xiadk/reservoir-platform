package com.pcxx.reservoir.module.record.meta;

import org.springframework.stereotype.Component;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 六类数据的字段元数据注册中心（单一数据源）
 * 前端表格渲染与 Excel 表头均以此为准
 */
@Component
public class CategoryRegistry {

    private static final List<ColumnMeta> COMMON = List.of(
            new ColumnMeta("sampleDate", "采样日期", "date"),
            new ColumnMeta("basin", "所属流域", "text"),
            new ColumnMeta("period", "水期", "period"),
            new ColumnMeta("site", "点位", "text"),
            new ColumnMeta("seq", "序号", "num")
    );

    /** 浮游植物专属列：不含所属流域，表头按用户要求固定 */
    private static final List<ColumnMeta> PHYTO = List.of(
            new ColumnMeta("sampleDate", "采样日期", "date"),
            new ColumnMeta("period", "水期", "period"),
            new ColumnMeta("site", "点位", "text"),
            new ColumnMeta("seq", "序号", "num"),
            new ColumnMeta("phylum", "门类", "text"),
            new ColumnMeta("chineseName", "中文名", "text"),
            new ColumnMeta("latin", "拉丁文名", "text"),
            new ColumnMeta("density", "密度(cells/L)", "num"),
            new ColumnMeta("biomass", "生物量(mg/L)", "num"),
            new ColumnMeta("totalDensity", "总密度(cells/L)", "num"),
            new ColumnMeta("totalBiomass", "总生物量(mg/L)", "num"),
            new ColumnMeta("remark", "备注", "text")
    );

    private static final List<ColumnMeta> BIO = List.of(
            new ColumnMeta("order", "目", "text"),
            new ColumnMeta("family", "科", "text"),
            new ColumnMeta("genus", "属", "text"),
            new ColumnMeta("species", "种", "text"),
            new ColumnMeta("latin", "拉丁文名", "text"),
            new ColumnMeta("count", "数量（尾）", "num"),
            new ColumnMeta("biomass", "生物量(g)", "num"),
            new ColumnMeta("totalCount", "总数量（尾）", "num"),
            new ColumnMeta("totalBiomass", "总生物量(g)", "num")
    );

    private final Map<String, CategoryMeta> registry;

    public CategoryRegistry() {
        List<CategoryMeta> all = List.of(
                new CategoryMeta("phytoplankton", "浮游植物", PHYTO),
                new CategoryMeta("zooplankton", "浮游动物", merge(COMMON, BIO)),
                new CategoryMeta("fish", "鱼类", merge(COMMON, BIO)),
                new CategoryMeta("water", "水质", merge(COMMON, List.of(
                        new ColumnMeta("item", "监测指标", "text"),
                        new ColumnMeta("value", "检测值", "num"),
                        new ColumnMeta("unit", "单位", "text"),
                        new ColumnMeta("grade", "水质类别", "text"),
                        new ColumnMeta("compliance", "达标情况", "text")))),
                new CategoryMeta("littoral", "湖库岸带", merge(COMMON, List.of(
                        new ColumnMeta("zoneType", "岸带类型", "text"),
                        new ColumnMeta("width", "岸带宽度(m)", "num"),
                        new ColumnMeta("coverage", "植被覆盖度(%)", "num"),
                        new ColumnMeta("dominant", "优势植物", "text"),
                        new ColumnMeta("disturbance", "人为干扰程度", "text")))),
                new CategoryMeta("buffer", "缓冲带面积", merge(COMMON, List.of(
                        new ColumnMeta("bufferType", "缓冲带类型", "text"),
                        new ColumnMeta("area", "面积(km²)", "num"),
                        new ColumnMeta("ratio", "占库周比例(%)", "num"),
                        new ColumnMeta("landUse", "主要土地利用", "text"),
                        new ColumnMeta("source", "数据来源", "text"))))
        );
        this.registry = all.stream().collect(Collectors.toMap(CategoryMeta::getId, m -> m, (a, b) -> a, LinkedHashMap::new));
    }

    private static List<ColumnMeta> merge(List<ColumnMeta> a, List<ColumnMeta> b) {
        List<ColumnMeta> list = new ArrayList<>(a);
        list.addAll(b);
        return Collections.unmodifiableList(list);
    }

    public List<CategoryMeta> all() {
        return new ArrayList<>(registry.values());
    }

    public CategoryMeta get(String id) {
        return registry.get(id);
    }

    public boolean exists(String id) {
        return registry.containsKey(id);
    }
}
