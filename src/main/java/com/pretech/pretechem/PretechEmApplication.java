package com.pretech.pretechem;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
@MapperScan("com.pretech.pretechem.mapper")
public class PretechEmApplication {

    public static void main(String[] args) {
        SpringApplication.run(PretechEmApplication.class, args);
    }
}
