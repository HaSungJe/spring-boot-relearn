package com.example.board.member.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.board.common.domain.BusinessException;
import com.example.board.common.domain.ErrorCode;
import com.example.board.member.application.port.in.GetMemberInfoQuery;
import com.example.board.member.application.port.in.MemberInfo;
import com.example.board.member.application.port.in.RegisterMemberCommand;
import com.example.board.member.application.port.in.RegisterMemberUseCase;
import com.example.board.support.ServiceTestSupport;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * 내 정보 조회 유스케이스 테스트 (GET /api/members/me).
 */
class GetMemberInfoServiceTest extends ServiceTestSupport {

	@Autowired
	private GetMemberInfoQuery getMemberInfoQuery;

	@Autowired
	private RegisterMemberUseCase registerMemberUseCase;

	@Test
	void 회원_정보를_반환한다() {
		Long id = registerMemberUseCase.register(new RegisterMemberCommand("hong@example.com", "password1", "홍길동")).id();

		MemberInfo info = getMemberInfoQuery.getMemberInfo(id);

		assertThat(info).isEqualTo(new MemberInfo(id, "hong@example.com", "홍길동"));
	}

	@Test
	void 없는_회원이면_MEMBER_NOT_FOUND() {
		// 토큰은 유효하지만 DB 를 초기화해서 회원이 사라진 경우 등
		assertThatThrownBy(() -> getMemberInfoQuery.getMemberInfo(999L))
			.isInstanceOf(BusinessException.class)
			.extracting("errorCode").isEqualTo(ErrorCode.MEMBER_NOT_FOUND);
	}
}
