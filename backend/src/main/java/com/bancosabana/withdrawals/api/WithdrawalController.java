package com.bancosabana.withdrawals.api;

import com.bancosabana.withdrawals.service.WithdrawalService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/v1/retiros")
public class WithdrawalController {

    private final WithdrawalService withdrawalService;

    public WithdrawalController(WithdrawalService withdrawalService) {
        this.withdrawalService = withdrawalService;
    }

    @PostMapping
    public Mono<ResponseEntity<WithdrawalCreatedResponse>> create(
            @RequestHeader(value = "X-Cliente-Id", required = false) String customerId,
            @RequestBody CreateWithdrawalRequest request
    ) {
        return withdrawalService.create(customerId, request)
                .map(body -> ResponseEntity.status(HttpStatus.CREATED).body(body));
    }

    @GetMapping
    public Mono<WithdrawalListResponse> list(
            @RequestHeader(value = "X-Cliente-Id", required = false) String customerId,
            @RequestParam(required = false) String cuenta,
            @RequestParam(required = false) String cursor
    ) {
        return withdrawalService.list(customerId, cuenta, cursor);
    }
}
