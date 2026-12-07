package com.example.board.common.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

/**
 * JPA Auditing 을 켠다.
 * {@code @CreatedDate}, {@code @LastModifiedDate} 가 붙은 필드를 저장·수정할 때 자동으로 채워준다.
 */
@Configuration
@EnableJpaAuditing
public class JpaConfig {
}
