package com.relearn.common.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Swagger(OpenAPI) 문서 — UI: /swagger-ui.html, JSON: /v3/api-docs */
@Configuration
public class OpenApiConfig {

    /** 보호된 핸들러에 {@code @SecurityRequirement(name = BEARER_AUTH)} 로 붙인다 */
    public static final String BEARER_AUTH = "bearerAuth";

    /** 문서 정보와 Bearer 토큰 입력 스킴 */
    @Bean
    public OpenAPI openAPI() {
        return new OpenAPI()
                .info(new Info().title("Relearn API").version("v1").description("회원 인증 · 게시판 REST API"))
                .components(new Components().addSecuritySchemes(BEARER_AUTH,
                        new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")));
    }
}
