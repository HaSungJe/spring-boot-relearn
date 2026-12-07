package com.example.board.member.adapter.out.persistence;

import com.example.board.common.domain.BusinessException;
import com.example.board.common.domain.ErrorCode;
import com.example.board.member.application.port.out.LoadMemberPort;
import com.example.board.member.application.port.out.SaveMemberPort;
import com.example.board.member.domain.Email;
import com.example.board.member.domain.Member;
import java.sql.SQLException;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;

/**
 * 회원 포트(LoadMemberPort, SaveMemberPort)를 JPA 로 구현한 어댑터.
 * 도메인 ↔ JPA 엔티티 변환과, DB 예외 → 도메인 예외 변환을 여기서 한다.
 */
@Component
@RequiredArgsConstructor
public class MemberPersistenceAdapter implements LoadMemberPort, SaveMemberPort {

	/** PostgreSQL 의 unique 제약 위반 SQLState */
	private static final String UNIQUE_VIOLATION = "23505";

	private final MemberJpaRepository memberJpaRepository;

	@Override
	public Optional<Member> findById(Long id) {
		return memberJpaRepository.findById(id).map(MemberJpaEntity::toDomain);
	}

	@Override
	public Optional<Member> findByEmail(Email email) {
		return memberJpaRepository.findByEmail(email.value()).map(MemberJpaEntity::toDomain);
	}

	@Override
	public boolean existsByEmail(Email email) {
		return memberJpaRepository.existsByEmail(email.value());
	}

	@Override
	public Member save(Member member) {
		try {
			// saveAndFlush: INSERT 를 바로 실행해서 unique 위반을 이 자리에서 잡을 수 있게 한다
			return memberJpaRepository.saveAndFlush(MemberJpaEntity.from(member)).toDomain();
		}
		catch (DataIntegrityViolationException e) {
			// 동시에 같은 이메일로 가입하면 서비스의 중복 검사를 둘 다 통과할 수 있다. 최종 방어선은 DB unique 제약이다.
			if (isUniqueViolation(e)) {
				throw new BusinessException(ErrorCode.DUPLICATE_EMAIL);
			}
			throw e;
		}
	}

	private static boolean isUniqueViolation(Throwable e) {
		for (Throwable cause = e; cause != null; cause = cause.getCause()) {
			if (cause instanceof SQLException sqlException && UNIQUE_VIOLATION.equals(sqlException.getSQLState())) {
				return true;
			}
		}
		return false;
	}
}
