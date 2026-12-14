package com.relearn;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** relearn API 서버 진입점 — com.relearn 아래 모듈(user · board · common)을 스캔한다 */
@SpringBootApplication
public class RelearnApplication {

    /** 서버 실행 */
    public static void main(String[] args) {
        SpringApplication.run(RelearnApplication.class, args);
    }
}
