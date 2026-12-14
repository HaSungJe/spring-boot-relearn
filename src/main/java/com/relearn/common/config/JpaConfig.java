package com.relearn.common.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

/** JPA Auditing — 생성일·수정일 자동 기록 */
@Configuration
@EnableJpaAuditing
public class JpaConfig {
}
