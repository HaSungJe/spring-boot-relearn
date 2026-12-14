package com.relearn.user;

import com.relearn.common.config.JwtProperties;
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
import com.relearn.user.security.TokenHash;
import com.relearn.user.security.TokenProvider;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** 회원가입 · 로그인 · 토큰 재발급 — DB 는 interfaces 의 저장소로만 다룬다 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserService {

    /** BCrypt 가 처리하는 최대 길이 */
    private static final int BCRYPT_MAX_BYTES = 72;
    private static final String TOKEN_TYPE = "Bearer";
    private static final String LOGIN_FAILED = "아이디 또는 비밀번호가 올바르지 않습니다.";
    private static final String REFRESH_FAILED = "다시 로그인해 주세요.";

    private final UserRepositoryInterface userRepository;
    private final RefreshTokenRepositoryInterface refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final TokenProvider tokenProvider;
    private final JwtProperties jwtProperties;

    /** 발급한 토큰 한 쌍 — 로그인·재발급 응답으로 옮겨 담는다 */
    private record IssuedTokens(String accessToken, String refreshToken, Instant accessTokenExpiresAt, Instant refreshTokenExpiresAt) {
    }

    /** 회원가입 — 동시 가입 경합은 save 시점 유니크 위반이 409 로 바뀐다 */
    @Transactional
    public SignupResponseDto signup(SignupRequestDto request) {
        // ① 중복 확인
        if (userRepository.existsByLoginId(request.getLoginId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "이미 사용 중인 아이디입니다.");
        }
        // ② 비밀번호 해시
        String passwordHash = passwordEncoder.encode(request.getPassword());
        // ③ 회원 저장
        UserEntity user = userRepository.save(UserEntity.create(request.getLoginId(), passwordHash, request.getName(), request.getBirth()));
        // ④ 회원 반환
        return SignupResponseDto.from(user);
    }

    /** 로그인 — 기기마다 refresh 행이 하나씩 생긴다. 72바이트 초과 비밀번호는 BCrypt 비교 전에 걸러 401 */
    @Transactional
    public LoginResponseDto login(LoginRequestDto request) {
        // ① 회원 찾기 → ② 비밀번호 확인 (없는 아이디와 틀린 비밀번호는 같은 응답)
        UserEntity user = userRepository.findByLoginId(request.getLoginId())
                .filter(found -> request.getPassword().getBytes(StandardCharsets.UTF_8).length <= BCRYPT_MAX_BYTES
                        && passwordEncoder.matches(request.getPassword(), found.getPassword()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, LOGIN_FAILED));
        // ③ 토큰 발급 → ④ refresh 저장
        IssuedTokens tokens = issueTokens(user, Instant.now());
        // ⑤ 토큰 반환
        return new LoginResponseDto(tokens.accessToken(), tokens.refreshToken(), TOKEN_TYPE,
                tokens.accessTokenExpiresAt(), tokens.refreshTokenExpiresAt());
    }

    /** 토큰 재발급 — 이전 refresh 는 유예 시간만 더 쓸 수 있다 */
    @Transactional
    public TokenRefreshResponseDto refresh(TokenRefreshRequestDto request) {
        Instant now = Instant.now();
        // ① 토큰 찾기 → ② 만료 확인
        RefreshTokenEntity current = refreshTokenRepository.findByTokenHash(TokenHash.sha256Hex(request.getRefreshToken()))
                .filter(token -> token.getExpiresAt().isAfter(now))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, REFRESH_FAILED));
        // ③ 새 토큰 발급
        IssuedTokens tokens = issueTokens(current.getUser(), now);
        // ④ 이전 토큰 유예 — 만료를 지금 + 유예 시간으로 당긴다. 이미 더 이르면 그대로(유예 중 재발급으로 수명이 늘지 않게)
        Instant graceEnd = now.plus(jwtProperties.refreshGracePeriod());
        if (current.getExpiresAt().isAfter(graceEnd)) {
            current.changeExpiresAt(graceEnd);
            refreshTokenRepository.save(current);
        }
        // ⑤ 토큰 반환
        return new TokenRefreshResponseDto(tokens.accessToken(), tokens.refreshToken(), TOKEN_TYPE,
                tokens.accessTokenExpiresAt(), tokens.refreshTokenExpiresAt());
    }

    /** access·refresh 한 쌍을 만들고 refresh 해시를 저장한다 */
    private IssuedTokens issueTokens(UserEntity user, Instant now) {
        String accessToken = tokenProvider.createAccessToken(user.getId(), now);
        String refreshToken = tokenProvider.createRefreshToken();
        Instant accessExpiresAt = now.plus(jwtProperties.accessTokenTtl());
        Instant refreshExpiresAt = now.plus(jwtProperties.refreshTokenTtl());
        refreshTokenRepository.save(RefreshTokenEntity.issue(user, TokenHash.sha256Hex(refreshToken), refreshExpiresAt));
        return new IssuedTokens(accessToken, refreshToken, accessExpiresAt, refreshExpiresAt);
    }
}
