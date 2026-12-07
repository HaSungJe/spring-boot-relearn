package com.example.board.member.adapter.out.persistence;

import com.example.board.common.adapter.out.persistence.BaseTimeEntity;
import com.example.board.member.domain.Email;
import com.example.board.member.domain.Member;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * members 테이블과 매핑되는 JPA 엔티티.
 * 도메인 모델(Member)과 분리되어 있어서, DB 구조가 바뀌어도 도메인 코드는 영향을 받지 않는다.
 */
@Entity
@Table(name = "members")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED) // JPA 는 기본 생성자가 필요하다
public class MemberJpaEntity extends BaseTimeEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, unique = true, length = 100)
	private String email;

	@Column(nullable = false, length = 100)
	private String password;

	@Column(nullable = false, length = 20)
	private String nickname;

	private MemberJpaEntity(Long id, String email, String password, String nickname) {
		this.id = id;
		this.email = email;
		this.password = password;
		this.nickname = nickname;
	}

	/** 도메인 → 엔티티 */
	public static MemberJpaEntity from(Member member) {
		return new MemberJpaEntity(member.getId(), member.getEmail().value(), member.getPasswordHash(),
				member.getNickname());
	}

	/** 엔티티 → 도메인 */
	public Member toDomain() {
		return Member.of(id, new Email(email), password, nickname);
	}
}
