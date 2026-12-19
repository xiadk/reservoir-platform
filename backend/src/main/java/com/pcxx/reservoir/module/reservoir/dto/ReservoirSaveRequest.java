package com.pcxx.reservoir.module.reservoir.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 新增水库请求：编码可留空（服务端自动生成），流域/行政区可选
 */
@Data
public class ReservoirSaveRequest {
    @NotBlank(message = "水库名称不能为空")
    @Size(max = 64, message = "水库名称最长 64 字")
    private String name;

    @Size(max = 32, message = "水库编码最长 32 字")
    private String code;

    @Size(max = 64, message = "所属流域最长 64 字")
    private String basin;

    @Size(max = 64, message = "行政区最长 64 字")
    private String district;
}
