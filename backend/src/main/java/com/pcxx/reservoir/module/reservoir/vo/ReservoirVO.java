package com.pcxx.reservoir.module.reservoir.vo;

import lombok.Data;

@Data
public class ReservoirVO {
    private Long id;
    private String code;
    private String name;
    private String basin;
    private String district;
    private long recordCount;
    private long categoryCount;
    private Integer yearMin;
    private Integer yearMax;
}
