package com.pcxx.reservoir;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

/**
 * 应用启动类
 */
@SpringBootApplication
@MapperScan("com.pcxx.reservoir.module.*.mapper")
@EnableAsync
public class ReservoirApplication {

    public static void main(String[] args) {
        SpringApplication.run(ReservoirApplication.class, args);
    }
}
