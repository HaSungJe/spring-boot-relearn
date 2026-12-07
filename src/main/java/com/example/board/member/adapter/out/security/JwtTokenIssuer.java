package com.example.board.member.adapter.out.security;

import com.example.board.common.config.JwtProperties;
import com.example.board.member.application.port.out.IssuedToken;
import com.example.board.member.application.port.out.TokenIssuer;
import java.time.Duration;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Component;

/**
 * TokenIssuer 포트를 Spring Security 의 JwtEncoder 로 구현한 어댑터.
 * 토큰 내용: sub = 회원 id, iat = 발급 시각, exp = 만료 시각
 */
@Component
@RequiredArgsConstructor
public class JwtTokenIssuer implements TokenIssuer {

	private final JwtEncoder jwtEncoder;
	private final JwtProperties jwtProperties;

	@Override
	public IssuedToken issue(Long memberId) {
		Instant now = Instant.now();
		Duration expiration = jwtProperties.expiration();

		JwtClaimsSet claims = JwtClaimsSet.builder()
			.subject(String.valueOf(memberId))
			.issuedAt(now)
			.expiresAt(now.plus(expiration))
			.build();
		JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();

		String token = jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
		return new IssuedToken(token, expiration.toSeconds());
	}
}
