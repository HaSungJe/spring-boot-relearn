package com.example.board.member.application.service;

import com.example.board.common.domain.BusinessException;
import com.example.board.common.domain.ErrorCode;
import com.example.board.member.application.port.in.GetMemberInfoQuery;
import com.example.board.member.application.port.in.MemberInfo;
import com.example.board.member.application.port.out.LoadMemberPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class GetMemberInfoService implements GetMemberInfoQuery {

	private final LoadMemberPort loadMemberPort;

	@Override
	public MemberInfo getMemberInfo(Long memberId) {
		return loadMemberPort.findById(memberId)
			.map(MemberInfo::from)
			.orElseThrow(() -> new BusinessException(ErrorCode.MEMBER_NOT_FOUND));
	}
}
