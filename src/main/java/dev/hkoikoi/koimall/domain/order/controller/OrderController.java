package dev.hkoikoi.koimall.domain.order.controller;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import dev.hkoikoi.koimall.common.response.ApiResponse;
import dev.hkoikoi.koimall.common.security.AuthenticatedMember;
import dev.hkoikoi.koimall.domain.order.dto.CreateOrderRequest;
import dev.hkoikoi.koimall.domain.order.dto.OrderResponse;
import dev.hkoikoi.koimall.domain.order.service.OrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping(value = "/api/v1/orders", produces = {"application/json", "application/*+json"})
@RequiredArgsConstructor
public class OrderController {

	private final OrderService orderService;

	@PostMapping
	@PreAuthorize("hasRole('USER')")
	@ResponseStatus(HttpStatus.CREATED)
	public ApiResponse<OrderResponse> createOrder(
		@AuthenticationPrincipal AuthenticatedMember member,
		@Valid @RequestBody CreateOrderRequest request
	) {
		return ApiResponse.of(orderService.createOrder(member.memberId(), request));
	}
}
