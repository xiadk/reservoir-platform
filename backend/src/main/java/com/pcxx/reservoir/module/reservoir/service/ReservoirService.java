package com.pcxx.reservoir.module.reservoir.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.pcxx.reservoir.module.record.entity.SurveyRecord;
import com.pcxx.reservoir.module.record.mapper.SurveyRecordMapper;
import com.pcxx.reservoir.module.reservoir.entity.Reservoir;
import com.pcxx.reservoir.module.reservoir.mapper.ReservoirMapper;
import com.pcxx.reservoir.module.reservoir.vo.ReservoirVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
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
}
