package dev.hkoikoi.koimall.domain.member.controller;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import dev.hkoikoi.koimall.common.response.ApiResponse;
import dev.hkoikoi.koimall.common.security.AuthenticatedMember;
import dev.hkoikoi.koimall.domain.member.dto.CreateMemberRequest;
import dev.hkoikoi.koimall.domain.member.dto.MemberResponse;
import dev.hkoikoi.koimall.domain.member.dto.UpdateMemberRequest;
import dev.hkoikoi.koimall.domain.member.service.MemberService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping(value = "/api/v1/members", produces = {"application/json", "application/*+json"})
@RequiredArgsConstructor
public class MemberController {

	private final MemberService memberService;

	@GetMapping("/me")
	public ApiResponse<MemberResponse> getMe(@AuthenticationPrincipal AuthenticatedMember member) {
		return ApiResponse.of(memberService.getMember(member.memberId()));
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public ApiResponse<MemberResponse> createMember(@Valid @RequestBody CreateMemberRequest request) {
		return ApiResponse.of(memberService.createMember(request));
	}

	@PatchMapping("/me")
	public ApiResponse<MemberResponse> updateMember(
		@AuthenticationPrincipal AuthenticatedMember member,
		@Valid @RequestBody UpdateMemberRequest request
	) {
		return ApiResponse.of(memberService.updateMember(member.memberId(), request));
	}
}
