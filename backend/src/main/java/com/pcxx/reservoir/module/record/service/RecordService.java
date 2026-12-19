package com.pcxx.reservoir.module.record.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.pcxx.reservoir.common.BusinessException;
import com.pcxx.reservoir.common.PageResult;
import com.pcxx.reservoir.common.ResultCode;
import com.pcxx.reservoir.module.record.dto.RecordQuery;
import com.pcxx.reservoir.module.record.dto.RecordSaveRequest;
import com.pcxx.reservoir.module.record.entity.SurveyRecord;
import com.pcxx.reservoir.module.record.mapper.SurveyRecordMapper;
import com.pcxx.reservoir.module.record.meta.CategoryMeta;
import com.pcxx.reservoir.module.record.meta.CategoryRegistry;
import com.pcxx.reservoir.module.record.vo.RecordVO;
import com.pcxx.reservoir.module.record.vo.StatsVO;
import com.pcxx.reservoir.module.reservoir.entity.Reservoir;
import com.pcxx.reservoir.module.reservoir.mapper.ReservoirMapper;
import com.pcxx.reservoir.util.JsonUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 调查记录服务：筛选、分页、统计、CRUD
 */
@Service
@RequiredArgsConstructor
public class RecordService {

    private final SurveyRecordMapper recordMapper;
    private final ReservoirMapper reservoirMapper;
    private final CategoryRegistry categoryRegistry;
    private final JsonUtil jsonUtil;

    /** 构造公共查询条件，列表/统计/导出共用 */
    private LambdaQueryWrapper<SurveyRecord> buildQuery(RecordQuery q) {
        LambdaQueryWrapper<SurveyRecord> w = new LambdaQueryWrapper<>();
        w.eq(q.getReservoirId() != null, SurveyRecord::getReservoirId, q.getReservoirId())
         .eq(StringUtils.hasText(q.getCategory()), SurveyRecord::getCategory, q.getCategory())
         .eq(q.getYear() != null, SurveyRecord::getYear, q.getYear())
         .eq(StringUtils.hasText(q.getPeriod()), SurveyRecord::getPeriod, q.getPeriod())
         .eq(StringUtils.hasText(q.getSite()), SurveyRecord::getSite, q.getSite())
         .like(StringUtils.hasText(q.getKeyword()), SurveyRecord::getPayloadJson, q.getKeyword())
         .orderByDesc(SurveyRecord::getSampleDate)
         .orderByAsc(SurveyRecord::getSeqNo);
        return w;
    }

    private RecordVO toVO(SurveyRecord r, Map<Long, String> reservoirNames) {
        RecordVO vo = new RecordVO();
        vo.setId(r.getId());
        vo.setReservoirId(r.getReservoirId());
        vo.setReservoirName(reservoirNames.get(r.getReservoirId()));
        vo.setCategory(r.getCategory());
        vo.setSampleDate(r.getSampleDate() == null ? null : r.getSampleDate().toString());
        vo.setYear(r.getYear());
        vo.setPeriod(r.getPeriod());
        vo.setBasin(r.getBasin());
        vo.setSite(r.getSite());
        vo.setSeq(r.getSeqNo());
        Map<String, Object> fields = jsonUtil.readMap(r.getPayloadJson());
        vo.setFields(fields);
        return vo;
    }

    private Map<Long, String> reservoirNames() {
        return reservoirMapper.selectList(null).stream()
                .collect(Collectors.toMap(Reservoir::getId, Reservoir::getName, (a, b) -> a));
    }

    public PageResult<RecordVO> page(RecordQuery q) {
        Map<Long, String> names = reservoirNames();
        Page<SurveyRecord> page = new Page<>(q.getPage(), q.getSize());
        IPage<SurveyRecord> result = recordMapper.selectPage(page, buildQuery(q));
        List<RecordVO> vos = result.getRecords().stream().map(r -> toVO(r, names)).toList();
        return PageResult.of(vos, result.getTotal(), result.getCurrent(), result.getSize());
    }

    /** 返回当前筛选的全部记录（导出用） */
    public List<RecordVO> listAll(RecordQuery q) {
        Map<Long, String> names = reservoirNames();
        return recordMapper.selectList(buildQuery(q)).stream().map(r -> toVO(r, names)).toList();
    }

    public StatsVO stats(RecordQuery q) {
        List<RecordVO> rows = listAll(q);
        StatsVO s = new StatsVO();
        s.setRecordCount(rows.size());
        s.setSiteCount(rows.stream().map(RecordVO::getSite).filter(Objects::nonNull).distinct().count());
        if (!rows.isEmpty()) {
            s.setYearMin(rows.stream().mapToInt(r -> r.getYear() == null ? 0 : r.getYear()).min().orElse(0));
            s.setYearMax(rows.stream().mapToInt(r -> r.getYear() == null ? 0 : r.getYear()).max().orElse(0));
        }
        for (RecordVO r : rows) {
            Map<String, Object> f = r.getFields();
            if (f != null) {
                // 浮游植物没有 totalCount，用总密度兜底
                s.setTotalCount(s.getTotalCount() + num(f.get("totalCount") != null ? f.get("totalCount") : f.get("totalDensity")));
                s.setTotalBiomass(s.getTotalBiomass() + num(f.get("totalBiomass")));
            }
        }
        return s;
    }

    private double num(Object v) {
        if (v instanceof Number n) return n.doubleValue();
        if (v == null) return 0;
        try { return Double.parseDouble(v.toString()); } catch (Exception e) { return 0; }
    }

    @Transactional
    public Long create(RecordSaveRequest req) {
        validateCategory(req.getCategory());
        SurveyRecord r = new SurveyRecord();
        fill(r, req);
        r.setCreatedBy(currentUserId());
        recordMapper.insert(r);
        return r.getId();
    }

    @Transactional
    public void delete(Long id) {
        if (recordMapper.selectById(id) == null) throw new BusinessException(ResultCode.NOT_FOUND);
        recordMapper.deleteById(id);
    }

    /**
     * 修改记录：整行覆盖公共字段与品类载荷；basin/site/seq 允许清空（显式 set，避免默认忽略 null）
     */
    @Transactional
    public void update(Long id, RecordSaveRequest req) {
        SurveyRecord exist = recordMapper.selectById(id);
        if (exist == null) throw new BusinessException(ResultCode.NOT_FOUND);
        validateCategory(req.getCategory());
        Long reservoirId = req.getReservoirId() == null ? exist.getReservoirId() : req.getReservoirId();
        LocalDate date = req.getSampleDate();
        String payloadJson = jsonUtil.write(req.getPayload() == null ? Map.of() : req.getPayload());
        recordMapper.update(null, new LambdaUpdateWrapper<SurveyRecord>()
                .eq(SurveyRecord::getId, id)
                .set(SurveyRecord::getReservoirId, reservoirId)
                .set(SurveyRecord::getCategory, req.getCategory())
                .set(SurveyRecord::getSampleDate, date)
                .set(SurveyRecord::getYear, date == null ? LocalDate.now().getYear() : date.getYear())
                .set(SurveyRecord::getPeriod, StringUtils.hasText(req.getPeriod()) ? req.getPeriod() : "丰水期")
                .set(SurveyRecord::getBasin, req.getBasin())
                .set(SurveyRecord::getSite, req.getSite())
                .set(SurveyRecord::getSeqNo, req.getSeq())
                .set(SurveyRecord::getPayloadJson, payloadJson));
    }

    private void fill(SurveyRecord r, RecordSaveRequest req) {
        r.setReservoirId(req.getReservoirId());
        r.setCategory(req.getCategory());
        r.setSampleDate(req.getSampleDate());
        r.setYear(req.getSampleDate() == null ? LocalDate.now().getYear() : req.getSampleDate().getYear());
        r.setPeriod(StringUtils.hasText(req.getPeriod()) ? req.getPeriod() : "丰水期");
        r.setBasin(req.getBasin());
        r.setSite(req.getSite());
        r.setSeqNo(req.getSeq());
        r.setPayloadJson(jsonUtil.write(req.getPayload() == null ? Map.of() : req.getPayload()));
    }

    private void validateCategory(String category) {
        if (!StringUtils.hasText(category) || !categoryRegistry.exists(category)) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "未知的数据类别: " + category);
        }
    }

    private Long currentUserId() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof com.pcxx.reservoir.security.LoginUser lu) {
            return lu.getUser().getId();
        }
        return null;
    }

    /** 供 Excel 导出使用：类别列元数据 */
    public CategoryMeta columns(String category) {
        CategoryMeta m = categoryRegistry.get(category);
        if (m == null) throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "未知类别");
        return m;
    }
}
