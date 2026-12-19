package com.pcxx.reservoir.module.reservoir.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.pcxx.reservoir.common.BusinessException;
import com.pcxx.reservoir.module.record.entity.SurveyRecord;
import com.pcxx.reservoir.module.record.mapper.SurveyRecordMapper;
import com.pcxx.reservoir.module.reservoir.dto.ReservoirSaveRequest;
import com.pcxx.reservoir.module.reservoir.entity.Reservoir;
import com.pcxx.reservoir.module.reservoir.mapper.ReservoirMapper;
import com.pcxx.reservoir.module.reservoir.vo.ReservoirVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * 水库服务：列表 + 各类数据计数 + 覆盖年份
 */
@Service
@RequiredArgsConstructor
public class ReservoirService {

    private final ReservoirMapper reservoirMapper;
    private final SurveyRecordMapper recordMapper;

    public List<ReservoirVO> listWithStats() {
        List<Reservoir> reservoirs = reservoirMapper.selectList(
                new LambdaQueryWrapper<Reservoir>().orderByAsc(Reservoir::getId));
        List<SurveyRecord> records = recordMapper.selectList(null);
        Map<Long, List<SurveyRecord>> byRes = records.stream()
                .collect(Collectors.groupingBy(SurveyRecord::getReservoirId));

        return reservoirs.stream().map(r -> {
            ReservoirVO vo = new ReservoirVO();
            vo.setId(r.getId());
            vo.setCode(r.getCode());
            vo.setName(r.getName());
            vo.setBasin(r.getBasin());
            vo.setDistrict(r.getDistrict());
            List<SurveyRecord> rs = byRes.getOrDefault(r.getId(), List.of());
            vo.setRecordCount(rs.size());
            vo.setCategoryCount(rs.stream().map(SurveyRecord::getCategory).distinct().count());
            List<Integer> years = rs.stream().map(SurveyRecord::getYear).distinct().sorted().toList();
            vo.setYearMin(years.isEmpty() ? null : years.get(0));
            vo.setYearMax(years.isEmpty() ? null : years.get(years.size() - 1));
            return vo;
        }).toList();
    }

    /**
     * 新增水库：名称唯一；编码可留空由系统生成
     */
    @Transactional(rollbackFor = Exception.class)
    public ReservoirVO create(ReservoirSaveRequest req) {
        String name = req.getName() == null ? "" : req.getName().trim();
        if (name.isEmpty()) throw new BusinessException(400, "水库名称不能为空");
        Long dupName = reservoirMapper.selectCount(
                new LambdaQueryWrapper<Reservoir>().eq(Reservoir::getName, name));
        if (dupName != null && dupName > 0) throw new BusinessException(400, "水库「" + name + "」已存在");

        String code = req.getCode() == null ? "" : req.getCode().trim().toUpperCase();
        if (code.isEmpty()) {
            code = generateCode();
        } else if (reservoirMapper.selectCount(
                new LambdaQueryWrapper<Reservoir>().eq(Reservoir::getCode, code)) > 0) {
            throw new BusinessException(400, "水库编码「" + code + "」已被占用");
        }

        Reservoir r = new Reservoir();
        r.setCode(code);
        r.setName(name);
        r.setBasin(blankToNull(req.getBasin()));
        r.setDistrict(blankToNull(req.getDistrict()));
        reservoirMapper.insert(r);

        // 新水库暂无调查记录，统计值均为 0/空
        ReservoirVO vo = new ReservoirVO();
        vo.setId(r.getId());
        vo.setCode(r.getCode());
        vo.setName(r.getName());
        vo.setBasin(r.getBasin());
        vo.setDistrict(r.getDistrict());
        vo.setRecordCount(0);
        vo.setCategoryCount(0);
        return vo;
    }

    /**
     * 删除水库：存在调查记录时禁止删除，避免悬空数据
     */
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        Reservoir r = reservoirMapper.selectById(id);
        if (r == null) throw new BusinessException(404, "水库不存在");
        Long count = recordMapper.selectCount(
                new LambdaQueryWrapper<SurveyRecord>().eq(SurveyRecord::getReservoirId, id));
        if (count != null && count > 0) {
            throw new BusinessException(400, "「" + r.getName() + "」下仍有 " + count + " 条调查记录，请先删除记录后再删除水库");
        }
        reservoirMapper.deleteById(id);
    }

    /** 随机生成 6 位大写编码，冲突时重试 */
    private String generateCode() {
        for (int i = 0; i < 20; i++) {
            String c = "R" + UUID.randomUUID().toString().replace("-", "").substring(0, 5).toUpperCase();
            if (reservoirMapper.selectCount(
                    new LambdaQueryWrapper<Reservoir>().eq(Reservoir::getCode, c)) == 0) {
                return c;
            }
        }
        throw new BusinessException(500, "生成水库编码失败，请手动填写编码");
    }

    private String blankToNull(String s) {
        if (s == null) return null;
        String t = s.trim();
        return t.isEmpty() ? null : t;
    }
}
