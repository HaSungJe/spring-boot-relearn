package com.relearn.support;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * 통합 테스트 공통 부모 — service 테스트와 HTTP 테스트가 모두 상속한다.
 * 어노테이션이 같아야 Spring 컨텍스트와 DB 컨테이너를 한 번만 띄워 같이 쓴다.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
public abstract class IntegrationTestSupport {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    /** 테스트마다 데이터를 비운다 — FK 때문에 한 문장으로 */
    @BeforeEach
    void cleanDatabase() {
        jdbcTemplate.execute("TRUNCATE TABLE posts, refresh_tokens, users CASCADE");
    }
}
