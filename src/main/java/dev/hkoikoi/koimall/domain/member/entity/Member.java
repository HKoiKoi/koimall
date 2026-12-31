package dev.hkoikoi.koimall.domain.member.entity;

import dev.hkoikoi.koimall.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Table(
	name = "members",
	uniqueConstraints = @UniqueConstraint(
		name = "uk_members_email",
		columnNames = "email"
	)
)
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Member extends BaseEntity {

	@Id
	@Column(name = "member_id")
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false)
	private String email;

	@Column(nullable = false)
	private String password;

	@Column(nullable = false, length = 30)
	private String name;

	@Column(nullable = false, length = 20)
	@Enumerated(EnumType.STRING)
	private MemberRole role;

	//== 생성 메서드 ==//
	public static Member create(String email, String password, String name) {

		Member member = new Member();

		member.email = email;
		member.password = password;
		member.name = name;
		member.role = MemberRole.USER;

		return member;
	}

	public static Member createAdmin(String email, String password, String name) {

		Member member = new Member();

		member.email = email;
		member.password = password;
		member.name = name;
		member.role = MemberRole.ADMIN;

		return member;
	}

	//== 비즈니스 로직 ==//
	public void changeName(String name) {
		this.name = name;
	}
}
