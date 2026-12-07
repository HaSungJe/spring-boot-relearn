package com.example.board.common.config;

import com.example.board.common.adapter.in.web.CurrentMemberId;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springdoc.core.utils.SpringDocUtils;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Swagger(OpenAPI) 문서 설정.
 * UI: http://localhost:8080/swagger-ui.html   문서 JSON: /v3/api-docs
 */
@Configuration
public class OpenApiConfig {

	/** 보호된 API 에 @SecurityRequirement(name = BEARER_AUTH) 로 붙인다 */
	public static final String BEARER_AUTH = "bearerAuth";

	static {
		// @CurrentMemberId 파라미터는 클라이언트가 보내는 값이 아니므로 문서에서 숨긴다
		SpringDocUtils.getConfig().addAnnotationsToIgnore(CurrentMemberId.class);
	}

	@Bean
	public OpenAPI openAPI() {
		return new OpenAPI()
			.info(new Info().title("Board API").version("v1").description("Spring Boot 학습용 게시판 REST API"))
			// Swagger UI 의 "Authorize" 버튼에서 Bearer 토큰을 입력할 수 있게 한다
			.components(new Components().addSecuritySchemes(BEARER_AUTH,
					new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")));
	}
}
