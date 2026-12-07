package com.example.board.member.application.service;

import com.example.board.common.domain.BusinessException;
import com.example.board.common.domain.ErrorCode;
import com.example.board.member.application.port.in.MemberInfo;
import com.example.board.member.application.port.in.RegisterMemberCommand;
import com.example.board.member.application.port.in.RegisterMemberUseCase;
import com.example.board.member.application.port.out.LoadMemberPort;
import com.example.board.member.application.port.out.PasswordHasher;
import com.example.board.member.application.port.out.SaveMemberPort;
import com.example.board.member.domain.Email;
import com.example.board.member.domain.Member;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 회원가입 유스케이스 구현.
 * 1) 이메일 정규화 → 2) 중복 검사 → 3) 비밀번호 해시 → 4) 저장
 */
@Service
@Transactional
@RequiredArgsConstructor
public class RegisterMemberService implements RegisterMemberUseCase {

	private final LoadMemberPort loadMemberPort;
	private final SaveMemberPort saveMemberPort;
	private final PasswordHasher passwordHasher;

	@Override
	public MemberInfo register(RegisterMemberCommand command) {
		Email email = new Email(command.email());
		if (loadMemberPort.existsByEmail(email)) {
			throw new BusinessException(ErrorCode.DUPLICATE_EMAIL);
		}

		Member member = Member.register(email, passwordHasher.hash(command.rawPassword()), command.nickname());
		return MemberInfo.from(saveMemberPort.save(member));
	}
}
