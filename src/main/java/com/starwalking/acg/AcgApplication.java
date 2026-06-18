package com.starwalking.acg;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.EnableAspectJAutoProxy;

@SpringBootApplication
@EnableAspectJAutoProxy(exposeProxy = true)
@MapperScan("com.starwalking.acg.mapper")
public class AcgApplication {

    public static void main(String[] args) {
        SpringApplication.run(AcgApplication.class, args);
    }

}
