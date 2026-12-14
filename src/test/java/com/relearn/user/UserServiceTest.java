package com.relearn.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.relearn.support.IntegrationTestSupport;
import com.relearn.user.dtos.login.LoginRequestDto;
import com.relearn.user.dtos.login.LoginResponseDto;
import com.relearn.user.dtos.signup.SignupRequestDto;
import com.relearn.user.dtos.signup.SignupResponseDto;
import com.relearn.user.dtos.tokenrefresh.TokenRefreshRequestDto;
import com.relearn.user.dtos.tokenrefresh.TokenRefreshResponseDto;
import com.relearn.user.entities.RefreshTokenEntity;
import com.relearn.user.entities.UserEntity;
import com.relearn.user.interfaces.RefreshTokenRepositoryInterface;
import com.relearn.user.interfaces.UserRepositoryInterface;
import com.relearn.user.repositories.RefreshTokenJpaRepository;
import com.relearn.user.repositories.UserJpaRepository;
import com.relearn.user.security.TokenHash;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.web.server.ResponseStatusException;

/** 회원 service 테스트 — 실제 DB · BCrypt · JWT 로 확인한다 */
class UserServiceTest extends IntegrationTestSupport {

    private static final String LOGIN_ID = "hong123";
    private static final String PASSWORD = "password1!";
    private static final String LOGIN_FAILED = "아이디 또는 비밀번호가 올바르지 않습니다.";
    private static final String REFRESH_FAILED = "다시 로그인해 주세요.";

    @Autowired
    private UserService userService;

    @Autowired
    private UserRepositoryInterface userRepository;

    @Autowired
    private RefreshTokenRepositoryInterface refreshTokenRepository;

    /** 행 수 확인용 */
    @Autowired
    private UserJpaRepository userJpaRepository;

    /** 행 수 확인용 */
    @Autowired
    private RefreshTokenJpaRepository refreshTokenJpaRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtDecoder jwtDecoder;

    private SignupResponseDto signupHong() {
        return userService.signup(new SignupRequestDto(LOGIN_ID, PASSWORD, "홍길동", LocalDate.of(1990, 1, 31)));
    }

    private LoginResponseDto loginHong() {
        return userService.login(new LoginRequestDto(LOGIN_ID, PASSWORD));
    }

    private RefreshTokenEntity findRefreshRow(String refreshToken) {
        return refreshTokenRepository.findByTokenHash(TokenHash.sha256Hex(refreshToken)).orElseThrow();
    }

    // ---- 회원가입 ----

    @Test
    void 처음_쓰는_아이디로_가입하면_비밀번호를_해시로_저장한다() {
        SignupResponseDto response = signupHong();

        assertThat(response.getId()).matches("[0-9a-f]{32}");
        assertThat(response.getLoginId()).isEqualTo(LOGIN_ID);
        assertThat(response.getName()).isEqualTo("홍길동");
        assertThat(response.getBirth()).isEqualTo(LocalDate.of(1990, 1, 31));

        UserEntity saved = userRepository.findByLoginId(LOGIN_ID).orElseThrow();
        assertThat(saved.getPassword()).isNotEqualTo(PASSWORD);
        assertThat(passwordEncoder.matches(PASSWORD, saved.getPassword())).isTrue();
    }

    @Test
    void 이미_있는_아이디로_가입하면_409이고_회원은_늘지_않는다() {
        signupHong();

        assertThatThrownBy(this::signupHong)
                .isInstanceOfSatisfying(ResponseStatusException.class, e -> {
                    assertThat(e.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
                    assertThat(e.getReason()).isEqualTo("이미 사용 중인 아이디입니다.");
                });
        assertThat(userJpaRepository.count()).isEqualTo(1);
    }

    // ---- 로그인 ----

    @Test
    void 맞는_아이디_비밀번호면_검증되는_access와_저장된_refresh를_준다() {
        String userId = signupHong().getId();
        Instant before = Instant.now();

        LoginResponseDto tokens = loginHong();

        assertThat(tokens.getTokenType()).isEqualTo("Bearer");
        assertThat(jwtDecoder.decode(tokens.getAccessToken()).getSubject()).isEqualTo(userId);
        assertThat(tokens.getAccessTokenExpiresAt()).isBetween(before.plus(Duration.ofMinutes(20)), Instant.now().plus(Duration.ofMinutes(20)));
        assertThat(tokens.getRefreshTokenExpiresAt()).isBetween(before.plus(Duration.ofDays(365)), Instant.now().plus(Duration.ofDays(365)));

        RefreshTokenEntity row = findRefreshRow(tokens.getRefreshToken());
        assertThat(row.getUser().getId()).isEqualTo(userId);
        assertThat(row.getTokenHash()).isNotEqualTo(tokens.getRefreshToken());
    }

    @Test
    void 두_기기에서_로그인하면_두_refresh가_모두_저장되어_각자_재발급된다() {
        signupHong();

        LoginResponseDto phone = loginHong();
        LoginResponseDto pc = loginHong();

        assertThat(refreshTokenJpaRepository.count()).isEqualTo(2);
        assertThat(userService.refresh(new TokenRefreshRequestDto(phone.getRefreshToken())).getAccessToken()).isNotBlank();
        assertThat(userService.refresh(new TokenRefreshRequestDto(pc.getRefreshToken())).getAccessToken()).isNotBlank();
    }

    @Test
    void 비밀번호가_틀리면_401이고_refresh를_만들지_않는다() {
        signupHong();

        assertThatThrownBy(() -> userService.login(new LoginRequestDto(LOGIN_ID, "wrong-password")))
                .isInstanceOfSatisfying(ResponseStatusException.class, e -> {
                    assertThat(e.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
                    assertThat(e.getReason()).isEqualTo(LOGIN_FAILED);
                });
        assertThat(refreshTokenJpaRepository.count()).isZero();
    }

    @Test
    void 없는_아이디는_비밀번호가_틀릴_때와_같은_401() {
        assertThatThrownBy(() -> userService.login(new LoginRequestDto("nobody", PASSWORD)))
                .isInstanceOfSatisfying(ResponseStatusException.class, e -> {
                    assertThat(e.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
                    assertThat(e.getReason()).isEqualTo(LOGIN_FAILED);
                });
        assertThat(refreshTokenJpaRepository.count()).isZero();
    }

    @Test
    void 비밀번호가_72바이트를_넘으면_500이_아니라_같은_401() {
        signupHong();
        String over72Bytes = "가".repeat(30); // 30자 = 90바이트

        assertThatThrownBy(() -> userService.login(new LoginRequestDto(LOGIN_ID, over72Bytes)))
                .isInstanceOfSatisfying(ResponseStatusException.class, e -> {
                    assertThat(e.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
                    assertThat(e.getReason()).isEqualTo(LOGIN_FAILED);
                });
    }

    // ---- 토큰 재발급 ----

    @Test
    void 재발급하면_새_토큰을_주고_이전_refresh는_1분_뒤_이내로_만료된다() {
        String userId = signupHong().getId();
        LoginResponseDto old = loginHong();
        Instant before = Instant.now();

        TokenRefreshResponseDto renewed = userService.refresh(new TokenRefreshRequestDto(old.getRefreshToken()));

        assertThat(renewed.getRefreshToken()).isNotEqualTo(old.getRefreshToken());
        assertThat(jwtDecoder.decode(renewed.getAccessToken()).getSubject()).isEqualTo(userId);
        assertThat(findRefreshRow(renewed.getRefreshToken()).getUser().getId()).isEqualTo(userId);
        assertThat(findRefreshRow(old.getRefreshToken()).getExpiresAt())
                .isBetween(before, Instant.now().plus(Duration.ofMinutes(1)));
    }

    @Test
    void 재발급_직후_1분_안에는_이전_refresh로_또_재발급할_수_있다() {
        signupHong();
        LoginResponseDto old = loginHong();
        TokenRefreshResponseDto first = userService.refresh(new TokenRefreshRequestDto(old.getRefreshToken()));

        TokenRefreshResponseDto second = userService.refresh(new TokenRefreshRequestDto(old.getRefreshToken()));

        assertThat(second.getRefreshToken()).isNotEqualTo(first.getRefreshToken());
        assertThat(refreshTokenJpaRepository.count()).isEqualTo(3);
    }

    @Test
    void 유예_중인_refresh로_재발급해도_유예가_늘어나지_않는다() {
        signupHong();
        LoginResponseDto old = loginHong();
        userService.refresh(new TokenRefreshRequestDto(old.getRefreshToken()));
        Instant graceEnd = findRefreshRow(old.getRefreshToken()).getExpiresAt();

        userService.refresh(new TokenRefreshRequestDto(old.getRefreshToken()));

        assertThat(findRefreshRow(old.getRefreshToken()).getExpiresAt()).isEqualTo(graceEnd);
    }

    @Test
    void 저장된_적_없는_문자열로_재발급하면_401() {
        assertThatThrownBy(() -> userService.refresh(new TokenRefreshRequestDto("not-issued-token")))
                .isInstanceOfSatisfying(ResponseStatusException.class, e -> {
                    assertThat(e.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
                    assertThat(e.getReason()).isEqualTo(REFRESH_FAILED);
                });
        assertThat(refreshTokenJpaRepository.count()).isZero();
    }

    @Test
    void 만료된_refresh로_재발급하면_401이고_새_토큰을_만들지_않는다() {
        signupHong();
        UserEntity user = userRepository.findByLoginId(LOGIN_ID).orElseThrow();
        refreshTokenRepository.save(RefreshTokenEntity.issue(user, TokenHash.sha256Hex("expired-token"), Instant.now().minusSeconds(60)));

        assertThatThrownBy(() -> userService.refresh(new TokenRefreshRequestDto("expired-token")))
                .isInstanceOfSatisfying(ResponseStatusException.class, e -> {
                    assertThat(e.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
                    assertThat(e.getReason()).isEqualTo(REFRESH_FAILED);
                });
        assertThat(refreshTokenJpaRepository.count()).isEqualTo(1);
    }
}
