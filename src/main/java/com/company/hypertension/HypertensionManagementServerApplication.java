package com.company.hypertension;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@MapperScan({"com.company.hypertension.auth.mapper", "com.company.hypertension.dict.mapper", "com.company.hypertension.diagnosis.mapper"})
@SpringBootApplication
public class HypertensionManagementServerApplication {

    public static void main(String[] args) {
        SpringApplication.run(HypertensionManagementServerApplication.class, args);
    }
}
