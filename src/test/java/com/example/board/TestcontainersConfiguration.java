package com.example.board;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

/**
 * 테스트 전용 PostgreSQL 컨테이너.
 * 테스트가 시작될 때 Docker 로 새 PostgreSQL 을 띄우고, @ServiceConnection 이 datasource 설정을 이 컨테이너로 바꿔준다.
 * 그래서 개발용 DB(compose.yaml)의 데이터는 건드리지 않는다.
 */
@TestConfiguration(proxyBeanMethods = false)
public class TestcontainersConfiguration {

	@Bean
	@ServiceConnection
	PostgreSQLContainer postgresContainer() {
		return new PostgreSQLContainer(DockerImageName.parse("postgres:19-alpine"));
	}
}
