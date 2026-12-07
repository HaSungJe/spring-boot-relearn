package com.example.board.common.config;

import java.nio.charset.StandardCharsets;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.server.resource.web.BearerTokenResolver;
import org.springframework.security.oauth2.server.resource.web.DefaultBearerTokenResolver;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.OrRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.web.servlet.HandlerExceptionResolver;

/**
 * Spring Security 설정.
 * <p>
 * 요청은 컨트롤러(DispatcherServlet)에 닿기 전에 Security "필터 체인"을 먼저 지난다.
 * oauth2ResourceServer().jwt() 를 켜면 Authorization: Bearer 헤더의 JWT 를 Spring Security 가 직접 검증한다.
 * 그래서 토큰 검증 필터를 우리가 작성하지 않는다.
 */
@Configuration
@EnableConfigurationProperties(JwtProperties.class)
public class SecurityConfig {

	/**
	 * 로그인 없이 호출할 수 있는 요청.
	 * /api/auth/** 는 모든 메서드를 열어둔다. 그래야 GET /api/auth/signup 같은 잘못된 메서드에 401 대신 405 가 나간다.
	 */
	private static final RequestMatcher PUBLIC_ENDPOINTS = new OrRequestMatcher(
			PathPatternRequestMatcher.withDefaults().matcher("/api/auth/**"),
			PathPatternRequestMatcher.withDefaults().matcher(HttpMethod.GET, "/api/posts"),
			PathPatternRequestMatcher.withDefaults().matcher(HttpMethod.GET, "/api/posts/*"),
			PathPatternRequestMatcher.withDefaults().matcher("/swagger-ui.html"),
			PathPatternRequestMatcher.withDefaults().matcher("/swagger-ui/**"),
			PathPatternRequestMatcher.withDefaults().matcher("/v3/api-docs/**"),
			PathPatternRequestMatcher.withDefaults().matcher("/error"));

	private final HandlerExceptionResolver handlerExceptionResolver;

	/**
	 * Spring MVC 의 예외 처리기(@RestControllerAdvice 포함)를 주입받는다.
	 * 보안 필터에서 난 401/403 도 이 처리기로 넘겨서, 에러 응답 형식을 GlobalExceptionHandler 하나로 통일한다.
	 */
	public SecurityConfig(@Qualifier("handlerExceptionResolver") HandlerExceptionResolver handlerExceptionResolver) {
		this.handlerExceptionResolver = handlerExceptionResolver;
	}

	@Bean
	public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
		AuthenticationEntryPoint entryPoint = (request, response, exception) -> handlerExceptionResolver
			.resolveException(request, response, null, exception);
		AccessDeniedHandler accessDeniedHandler = (request, response, exception) -> handlerExceptionResolver
			.resolveException(request, response, null, exception);

		http
			// 쿠키·세션을 쓰지 않는 토큰 방식 API 라서 CSRF 방어와 세션이 필요 없다
			.csrf(csrf -> csrf.disable())
			.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
			.authorizeHttpRequests(auth -> auth
				.requestMatchers(PUBLIC_ENDPOINTS).permitAll()
				.anyRequest().authenticated())
			// Bearer 토큰 검증 (토큰이 없거나 잘못되면 entryPoint 가 호출된다)
			.oauth2ResourceServer(oauth2 -> oauth2
				.bearerTokenResolver(bearerTokenResolver())
				.jwt(Customizer.withDefaults())
				.authenticationEntryPoint(entryPoint)
				.accessDeniedHandler(accessDeniedHandler))
			// 토큰 없이 보호된 경로에 접근한 경우
			.exceptionHandling(exceptions -> exceptions
				.authenticationEntryPoint(entryPoint)
				.accessDeniedHandler(accessDeniedHandler));

		return http.build();
	}

	/**
	 * 공개 요청에서는 Authorization 헤더를 읽지 않는다.
	 * 기본 동작은 permitAll 경로라도 헤더에 잘못된(만료된) 토큰이 있으면 401 을 낸다.
	 * 그러면 만료된 토큰을 계속 붙여 보내는 클라이언트가 다시 로그인조차 할 수 없게 된다.
	 */
	private static BearerTokenResolver bearerTokenResolver() {
		DefaultBearerTokenResolver defaultResolver = new DefaultBearerTokenResolver();
		return request -> PUBLIC_ENDPOINTS.matches(request) ? null : defaultResolver.resolve(request);
	}

	/** 토큰 발급과 검증이 같은 키를 쓴다(대칭키, HS256) */
	@Bean
	public SecretKey jwtSecretKey(JwtProperties jwtProperties) {
		return new SecretKeySpec(jwtProperties.secret().getBytes(StandardCharsets.UTF_8), "HmacSHA256");
	}

	/** 토큰 발급용. 로그인 시 JwtTokenIssuer 가 사용한다 */
	@Bean
	public JwtEncoder jwtEncoder(SecretKey jwtSecretKey) {
		return NimbusJwtEncoder.withSecretKey(jwtSecretKey).build();
	}

	/** 토큰 검증용. 서명과 만료(exp)를 검사한다. oauth2ResourceServer().jwt() 가 이 빈을 사용한다 */
	@Bean
	public JwtDecoder jwtDecoder(SecretKey jwtSecretKey) {
		return NimbusJwtDecoder.withSecretKey(jwtSecretKey).macAlgorithm(MacAlgorithm.HS256).build();
	}
}
