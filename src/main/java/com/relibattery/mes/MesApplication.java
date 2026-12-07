package com.relibattery.mes;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 韧锂智电 MES 生产执行与质量追溯系统启动类。
 * 对应《可行性研究报告》5.5 数字化方案中的 MES / QMS / WMS 核心模块。
 */
@SpringBootApplication
public class MesApplication {

    public static void main(String[] args) {
        SpringApplication.run(MesApplication.class, args);
    }
}
