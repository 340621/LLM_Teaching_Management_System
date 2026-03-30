package com.itjay;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.mybatis.spring.annotation.MapperScan;

@SpringBootApplication
@MapperScan("com.itjay.mapper")
public class TeachingManagementSystemApplication {

    public static void main(String[] args) {
        SpringApplication.run(TeachingManagementSystemApplication.class, args);
    }

}
