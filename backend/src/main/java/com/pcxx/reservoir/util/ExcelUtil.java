package com.pcxx.reservoir.util;

import com.alibaba.excel.EasyExcel;
import com.alibaba.excel.ExcelWriter;
import com.alibaba.excel.write.metadata.WriteSheet;
import com.pcxx.reservoir.module.record.meta.CategoryMeta;
import com.pcxx.reservoir.module.record.meta.ColumnMeta;
import com.pcxx.reservoir.module.record.vo.RecordVO;
import org.springframework.stereotype.Component;

import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Excel 导出工具：按类别元数据动态生成表头
 */
@Component
public class ExcelUtil {

    /**
     * 导出记录到 Excel（列由 CategoryMeta 决定，字段从公共列 + fields 取值）
     */
    public void export(OutputStream out, CategoryMeta meta, List<RecordVO> rows) {
        List<List<String>> head = new ArrayList<>();
        for (ColumnMeta c : meta.getColumns()) {
            head.add(List.of(c.getLabel()));
        }

        List<List<Object>> data = new ArrayList<>();
        for (RecordVO r : rows) {
            List<Object> line = new ArrayList<>();
            Map<String, Object> f = r.getFields();
            for (ColumnMeta c : meta.getColumns()) {
                line.add(resolve(c.getKey(), r, f));
            }
            data.add(line);
        }

        ExcelWriter writer = EasyExcel.write(out).head(head).build();
        WriteSheet sheet = EasyExcel.writerSheet(meta.getLabel()).build();
        writer.write(data, sheet);
        writer.finish();
    }

    private Object resolve(String key, RecordVO r, Map<String, Object> f) {
        return switch (key) {
            case "sampleDate" -> r.getSampleDate();
            case "basin" -> r.getBasin();
            case "period" -> r.getPeriod();
            case "site" -> r.getSite();
            case "seq" -> r.getSeq();
            default -> f == null ? null : f.get(key);
        };
    }
}
