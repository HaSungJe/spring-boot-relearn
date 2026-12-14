package com.relearn.user.dtos.signup;

import com.relearn.common.validation.MaxUtf8Bytes;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

/** 회원가입 요청 */
public final class SignupRequestDto {

    @Schema(description = "아이디 (4~20자, 영문 소문자·숫자)", example = "hong123")
    @Pattern(regexp = "^[a-z0-9]{4,20}$", message = "아이디는 4~20자의 영문 소문자와 숫자만 쓸 수 있습니다.")
    @NotBlank(message = "아이디를 입력해 주세요.")
    private final String loginId;

    @Schema(description = "비밀번호 (8~64자, UTF-8 72바이트 이하)", example = "password1!")
    @Size(min = 8, max = 64, message = "비밀번호는 8~64자여야 합니다.")
    @MaxUtf8Bytes(value = 72, message = "비밀번호는 UTF-8 기준 72바이트 이하여야 합니다.")
    @NotBlank(message = "비밀번호를 입력해 주세요.")
    private final String password;

    @Schema(description = "이름 (50자 이하)", example = "홍길동")
    @Size(max = 50, message = "이름은 50자 이하여야 합니다.")
    @NotBlank(message = "이름을 입력해 주세요.")
    private final String name;

    @Schema(description = "생년월일", example = "1990-01-31")
    @Past(message = "생년월일은 오늘보다 이전 날짜여야 합니다.")
    @NotNull(message = "생년월일을 입력해 주세요.")
    private final LocalDate birth;

    /** 요청 JSON 도 이 생성자로 만들어진다 — Jackson 이 매개변수 이름과 JSON 키를 맞춘다 */
    public SignupRequestDto(String loginId, String password, String name, LocalDate birth) {
        this.loginId = loginId;
        this.password = password;
        this.name = name;
        this.birth = birth;
    }

    public String getLoginId() { return loginId; }
    public String getPassword() { return password; }
    public String getName() { return name; }
    public LocalDate getBirth() { return birth; }
}
