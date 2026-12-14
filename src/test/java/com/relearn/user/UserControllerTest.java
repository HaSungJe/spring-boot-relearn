package com.relearn.user;

import static org.assertj.core.api.Assertions.assertThat;

import com.relearn.support.IntegrationTestSupport;
import com.relearn.user.dtos.login.LoginRequestDto;
import com.relearn.user.dtos.login.LoginResponseDto;
import com.relearn.user.dtos.signup.SignupRequestDto;
import com.relearn.user.repositories.UserJpaRepository;
import java.time.Instant;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

/** 회원 HTTP 계층 테스트 — 검증 응답 형식과 공개 경로의 토큰 무시 */
class UserControllerTest extends IntegrationTestSupport {

    @Autowired
    private MockMvcTester mvc;

    @Autowired
    private UserService userService;

    /** 행 수 확인용 */
    @Autowired
    private UserJpaRepository userJpaRepository;

    @Autowired
    private JwtEncoder jwtEncoder;

    @Test
    void 아이디에_대문자나_특수문자가_있으면_400과_loginId_사유() {
        String body = """
                {"loginId": "Hong!", "password": "password1!", "name": "홍길동", "birth": "1990-01-31"}
                """;

        assertThat(mvc.post().uri("/api/v1/user/signup").contentType(MediaType.APPLICATION_JSON).content(body))
                .hasStatus(HttpStatus.BAD_REQUEST)
                .bodyJson()
                .extractingPath("$.errors[0].field").isEqualTo("loginId");
        assertThat(userJpaRepository.count()).isZero();
    }

    @Test
    void 한글_비밀번호가_72바이트를_넘으면_500이_아니라_400과_password_사유() {
        String over72Bytes = "가".repeat(30); // 30자(64자 이내) = 90바이트
        String body = """
                {"loginId": "hong123", "password": "%s", "name": "홍길동", "birth": "1990-01-31"}
                """.formatted(over72Bytes);

        assertThat(mvc.post().uri("/api/v1/user/signup").contentType(MediaType.APPLICATION_JSON).content(body))
                .hasStatus(HttpStatus.BAD_REQUEST)
                .bodyJson()
                .extractingPath("$.errors[0].field").isEqualTo("password");
        assertThat(userJpaRepository.count()).isZero();
    }

    @Test
    void 만료된_access를_헤더에_붙여도_재발급은_200() {
        userService.signup(new SignupRequestDto("hong123", "password1!", "홍길동", LocalDate.of(1990, 1, 31)));
        LoginResponseDto tokens = userService.login(new LoginRequestDto("hong123", "password1!"));
        Instant past = Instant.now().minusSeconds(3600);
        JwtClaimsSet expiredClaims = JwtClaimsSet.builder().subject("1").issuedAt(past).expiresAt(past.plusSeconds(60)).build();
        String expiredAccess = jwtEncoder.encode(
                JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), expiredClaims)).getTokenValue();
        String body = """
                {"refreshToken": "%s"}
                """.formatted(tokens.getRefreshToken());

        assertThat(mvc.post().uri("/api/v1/user/refresh")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + expiredAccess)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
                .hasStatus(HttpStatus.OK)
                .bodyJson()
                .extractingPath("$.tokenType").isEqualTo("Bearer");
    }
}
