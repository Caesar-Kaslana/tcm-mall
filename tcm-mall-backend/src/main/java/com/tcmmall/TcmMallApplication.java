package com.tcmmall;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@MapperScan("com.tcmmall.mapper")
@ConfigurationPropertiesScan
public class TcmMallApplication {
    public static void main(String[] args) {
        SpringApplication.run(TcmMallApplication.class, args);
    }
}
