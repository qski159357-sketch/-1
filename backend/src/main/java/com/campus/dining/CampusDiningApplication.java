package com.campus.dining;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class CampusDiningApplication {
    public static void main(String[] args) {
        SpringApplication.run(CampusDiningApplication.class, args);
        System.out.println("======================================================");
        System.out.println("  校园用餐系统 (Campus Dining Admin) 启动成功!");
        System.out.println("  Context Path: /campus-admin  Port: 8080");
        System.out.println("======================================================");
    }
}
