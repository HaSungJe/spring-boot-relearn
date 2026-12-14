package com.relearn.user;

import com.relearn.user.dtos.login.LoginRequestDto;
import com.relearn.user.dtos.login.LoginResponseDto;
import com.relearn.user.dtos.signup.SignupRequestDto;
import com.relearn.user.dtos.signup.SignupResponseDto;
import com.relearn.user.dtos.tokenrefresh.TokenRefreshRequestDto;
import com.relearn.user.dtos.tokenrefresh.TokenRefreshResponseDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 회원 API — 가입 · 로그인 · 토큰 재발급 */
@Tag(name = "회원")
@RestController
@RequestMapping("/api/v1/user")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    /** 회원가입 */
    @PostMapping("/signup")
    @Operation(summary = "회원가입")
    public ResponseEntity<SignupResponseDto> signup(@Valid @RequestBody SignupRequestDto request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(userService.signup(request));
    }

    /** 로그인 */
    @PostMapping("/login")
    @Operation(summary = "로그인")
    public LoginResponseDto login(@Valid @RequestBody LoginRequestDto request) {
        return userService.login(request);
    }

    /** 토큰 재발급 */
    @PostMapping("/refresh")
    @Operation(summary = "토큰 재발급")
    public TokenRefreshResponseDto refresh(@Valid @RequestBody TokenRefreshRequestDto request) {
        return userService.refresh(request);
    }
}
