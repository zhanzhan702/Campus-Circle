package com.campus;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 校园圈（校园信息与活动交互平台）后端启动类。
 *
 * <p>技术栈：Spring Boot 4.1.2 + Spring Web MVC + Spring Data JPA + Spring Security +
 * JWT(jjwt 0.12) + MySQL 8 + Bean Validation + Lombok。</p>
 */
@SpringBootApplication
public class CampusApplication {

    public static void main(String[] args) {
        SpringApplication.run(CampusApplication.class, args);
    }
}
