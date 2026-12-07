package com.example.board.member.adapter.in.web;

import com.example.board.common.adapter.in.web.CurrentMemberId;
import com.example.board.common.config.OpenApiConfig;
import com.example.board.member.application.port.in.GetMemberInfoQuery;
import com.example.board.member.application.port.in.MemberInfo;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Member", description = "회원")
@RestController
@RequestMapping("/api/members")
@RequiredArgsConstructor
public class MemberController {

	private final GetMemberInfoQuery getMemberInfoQuery;

	@Operation(summary = "내 정보 조회", description = "로그인 토큰이 필요하다.")
	@SecurityRequirement(name = OpenApiConfig.BEARER_AUTH)
	@GetMapping("/me")
	public MemberInfo me(@CurrentMemberId Long memberId) {
		return getMemberInfoQuery.getMemberInfo(memberId);
	}
}
