package com.relearn.support;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

/** 테스트 전용 PostgreSQL 컨테이너 — datasource 가 이 컨테이너로 바뀌어 개발 DB 를 건드리지 않는다 */
@TestConfiguration(proxyBeanMethods = false)
public class TestcontainersConfiguration {

    /** PostgreSQL 컨테이너 */
    @Bean
    @ServiceConnection
    PostgreSQLContainer postgresContainer() {
        return new PostgreSQLContainer(DockerImageName.parse("postgres:18-alpine"));
    }
}
