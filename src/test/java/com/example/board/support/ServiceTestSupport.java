package com.example.board.support;

import com.example.board.TestcontainersConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * 서비스 테스트 공통 설정.
 * <p>
 * 실제 Spring 컨텍스트를 띄워서 실제 빈(서비스, JPA 어댑터, BCrypt, JWT)을 그대로 사용한다.
 * 모든 서비스 테스트가 이 클래스를 상속하면 Spring 컨텍스트와 DB 컨테이너를 한 번만 띄워서 같이 쓴다.
 */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
public abstract class ServiceTestSupport {

	@Autowired
	private JdbcTemplate jdbcTemplate;

	/** 테스트끼리 데이터가 섞이지 않도록 매 테스트 전에 테이블을 비운다 */
	@BeforeEach
	void cleanDatabase() {
		jdbcTemplate.execute("TRUNCATE TABLE members RESTART IDENTITY CASCADE");
	}
}
