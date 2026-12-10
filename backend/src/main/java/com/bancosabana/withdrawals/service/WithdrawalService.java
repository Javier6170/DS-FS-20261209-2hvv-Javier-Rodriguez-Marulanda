package com.bancosabana.withdrawals.service;

import com.bancosabana.withdrawals.api.ApiException;
import com.bancosabana.withdrawals.api.BeneficiaryResponse;
import com.bancosabana.withdrawals.api.CreateWithdrawalRequest;
import com.bancosabana.withdrawals.api.FieldIssue;
import com.bancosabana.withdrawals.api.WithdrawalCreatedResponse;
import com.bancosabana.withdrawals.api.WithdrawalItemResponse;
import com.bancosabana.withdrawals.api.WithdrawalListResponse;
import com.bancosabana.withdrawals.api.WithdrawalSummaryResponse;
import com.bancosabana.withdrawals.domain.Account;
import com.bancosabana.withdrawals.domain.ColombiaDay;
import com.bancosabana.withdrawals.domain.CustomerLimits;
import com.bancosabana.withdrawals.domain.DocumentRules;
import com.bancosabana.withdrawals.domain.EffectiveStatus;
import com.bancosabana.withdrawals.domain.InstantFormat;
import com.bancosabana.withdrawals.domain.Masking;
import com.bancosabana.withdrawals.domain.MoneyRules;
import com.bancosabana.withdrawals.repository.AccountSummary;
import com.bancosabana.withdrawals.repository.StoredOrder;
import com.bancosabana.withdrawals.repository.WithdrawalRepository;
import com.fasterxml.jackson.databind.JsonNode;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.reactive.TransactionalOperator;
import reactor.core.publisher.Mono;

@Service
public class WithdrawalService {

    private static final Logger LOGGER = LoggerFactory.getLogger(WithdrawalService.class);
    private static final int PAGE_SIZE = 20;

    private final WithdrawalRepository repository;
    private final WithdrawalCodeService codes;
    private final CursorCodec cursors;
    private final TransactionalOperator transactionalOperator;
    private final Clock clock;

    public WithdrawalService(
            WithdrawalRepository repository,
            WithdrawalCodeService codes,
            CursorCodec cursors,
            TransactionalOperator transactionalOperator,
            Clock clock
    ) {
        this.repository = repository;
        this.codes = codes;
        this.cursors = cursors;
        this.transactionalOperator = transactionalOperator;
        this.clock = clock;
    }

    public Mono<WithdrawalCreatedResponse> create(String customerId, CreateWithdrawalRequest request) {
        requireCustomer(customerId);
        ValidatedCreate validated = validateCreate(request);
        return transactionalOperator.transactional(createLocked(customerId, validated));
    }

    public Mono<WithdrawalListResponse> list(String customerId, String accountNumber, String cursor) {
        requireCustomer(customerId);
        if (accountNumber == null || accountNumber.isBlank()) {
            return Mono.error(new ApiException(400, "DATOS_INVALIDOS", "La cuenta es obligatoria", List.of(
                    new FieldIssue("cuenta", "La cuenta es obligatoria")
            )));
        }
        CursorCodec.Cursor decoded = cursor == null || cursor.isBlank() ? null : cursors.decode(cursor);
        Instant now = clock.instant();
        return authorizedAccount(customerId, accountNumber)
                .flatMap(account -> summary(account, now)
                        .flatMap(summary -> repository.page(
                                        account.accountNumber(),
                                        now.minus(Duration.ofDays(30)),
                                        decoded,
                                        PAGE_SIZE + 1
                                )
                                .collectList()
                                .map(orders -> toListResponse(summary, orders, now))));
    }

    private Mono<WithdrawalCreatedResponse> createLocked(String customerId, ValidatedCreate validated) {
        Instant now = clock.instant();
        return repository.lockAccount(validated.accountNumber())
                .switchIfEmpty(Mono.error(unauthorized()))
                .flatMap(account -> {
                    if (!customerId.equals(account.customerId())) {
                        return Mono.error(unauthorized());
                    }
                    if (!account.active()) {
                        return Mono.error(new ApiException(422, "CUENTA_NO_DISPONIBLE", "La cuenta no está disponible"));
                    }
                    ColombiaDay day = ColombiaDay.containing(now);
                    return repository.summarize(account.accountNumber(), now, day.startInclusive(), day.endExclusive())
                            .flatMap(summary -> persistIfAllowed(account, validated, summary, now));
                });
    }

    private Mono<WithdrawalCreatedResponse> persistIfAllowed(
            Account account,
            ValidatedCreate validated,
            AccountSummary summary,
            Instant now
    ) {
        CustomerLimits limits = CustomerLimits.forCustomer(account.customerId());
        if (summary.activeCount() >= limits.maxActiveOrders()) {
            return Mono.error(new ApiException(422, "MAXIMO_ORDENES_VIGENTES", "La cuenta alcanzó el máximo de órdenes vigentes"));
        }
        long available = account.balance() - summary.reservedAmount();
        if (available < validated.amount()) {
            return Mono.error(new ApiException(422, "SALDO_INSUFICIENTE", "El saldo disponible no cubre el monto"));
        }
        if (summary.dailyUsage() + validated.amount() > limits.dailyCap()) {
            return Mono.error(new ApiException(422, "TOPE_DIARIO_EXCEDIDO", "La orden supera el tope diario de la cuenta"));
        }
        String code = codes.generate();
        String salt = codes.newSalt();
        String hash = codes.hash(code, salt);
        Instant expiresAt = now.plus(Duration.ofMinutes(30));
        return repository.nextSequence()
                .flatMap(sequence -> {
                    String id = "RT-" + now.atZone(java.time.ZoneOffset.UTC).getYear() + "-" + String.format("%07d", sequence);
                    return repository.insertOrder(
                                    id,
                                    account.accountNumber(),
                                    validated.amount(),
                                    validated.documentType(),
                                    validated.documentNumber(),
                                    now,
                                    expiresAt,
                                    hash,
                                    salt
                            )
                            .thenReturn(new WithdrawalCreatedResponse(
                                    id,
                                    "VIGENTE",
                                    code,
                                    Masking.mask(account.accountNumber()),
                                    validated.amount(),
                                    new BeneficiaryResponse(validated.documentType(), Masking.mask(validated.documentNumber())),
                                    InstantFormat.utc(now),
                                    InstantFormat.utc(expiresAt),
                                    available - validated.amount(),
                                    limits.dailyCap() - (summary.dailyUsage() + validated.amount())
                            ))
                            .doOnSuccess(response -> LOGGER.info(
                                    "orden creada id={} cuenta={}",
                                    response.id(),
                                    Masking.mask(account.accountNumber())
                            ));
                });
    }

    private Mono<Account> authorizedAccount(String customerId, String accountNumber) {
        return repository.findAccount(accountNumber)
                .switchIfEmpty(Mono.error(unauthorized()))
                .flatMap(account -> customerId.equals(account.customerId())
                        ? Mono.just(account)
                        : Mono.error(unauthorized()));
    }

    private Mono<WithdrawalSummaryResponse> summary(Account account, Instant now) {
        ColombiaDay day = ColombiaDay.containing(now);
        CustomerLimits limits = CustomerLimits.forCustomer(account.customerId());
        return repository.summarize(account.accountNumber(), now, day.startInclusive(), day.endExclusive())
                .map(summary -> new WithdrawalSummaryResponse(
                        account.balance() - summary.reservedAmount(),
                        limits.dailyCap() - summary.dailyUsage(),
                        summary.activeCount()
                ));
    }

    private WithdrawalListResponse toListResponse(WithdrawalSummaryResponse summary, List<StoredOrder> orders, Instant now) {
        boolean hasNext = orders.size() > PAGE_SIZE;
        List<StoredOrder> page = hasNext ? orders.subList(0, PAGE_SIZE) : orders;
        List<WithdrawalItemResponse> items = page.stream()
                .map(order -> new WithdrawalItemResponse(
                        order.id(),
                        EffectiveStatus.of(order.status(), order.expiresAt(), now),
                        order.amount(),
                        new BeneficiaryResponse(order.documentType(), Masking.mask(order.documentNumber())),
                        InstantFormat.utc(order.createdAt()),
                        InstantFormat.utc(order.expiresAt()),
                        order.collectedAt() == null ? null : InstantFormat.utc(order.collectedAt())
                ))
                .toList();
        String next = null;
        if (hasNext) {
            StoredOrder last = page.get(page.size() - 1);
            next = cursors.encode(last.createdAt(), last.id());
        }
        return new WithdrawalListResponse(summary, items, next);
    }

    private ValidatedCreate validateCreate(CreateWithdrawalRequest request) {
        List<FieldIssue> issues = new ArrayList<>();
        if (request == null) {
            throw new ApiException(400, "DATOS_INVALIDOS", "La solicitud no tiene datos válidos", List.of(
                    new FieldIssue("solicitud", "El cuerpo es obligatorio")
            ));
        }
        if (request.cuenta() == null || request.cuenta().isBlank()) {
            issues.add(new FieldIssue("cuenta", "La cuenta es obligatoria"));
        }
        Long amount = readAmount(request.monto(), issues);
        if (request.beneficiario() == null) {
            issues.add(new FieldIssue("beneficiario", "El beneficiario es obligatorio"));
        } else {
            String type = request.beneficiario().tipoDocumento();
            String number = request.beneficiario().numeroDocumento();
            if (!DocumentRules.validType(type)) {
                issues.add(new FieldIssue("beneficiario.tipoDocumento", "El tipo de documento debe ser CC o CE"));
            } else if (!DocumentRules.validNumber(type, number)) {
                issues.add(new FieldIssue("beneficiario.numeroDocumento", "El número de documento no es válido"));
            }
        }
        if (!issues.isEmpty()) {
            throw new ApiException(400, "DATOS_INVALIDOS", "La solicitud tiene datos inválidos", issues);
        }
        return new ValidatedCreate(
                request.cuenta().trim(),
                amount,
                request.beneficiario().tipoDocumento(),
                request.beneficiario().numeroDocumento()
        );
    }

    private Long readAmount(JsonNode monto, List<FieldIssue> issues) {
        if (monto == null || monto.isNull()) {
            issues.add(new FieldIssue("monto", "El monto es obligatorio"));
            return null;
        }
        if (!monto.isNumber() || !monto.isIntegralNumber() || !monto.canConvertToLong()) {
            issues.add(new FieldIssue("monto", "El monto debe ser un entero en pesos"));
            return null;
        }
        long amount = monto.longValue();
        if (!MoneyRules.withinRange(amount)) {
            issues.add(new FieldIssue("monto", "El monto debe estar entre 20000 y 2000000"));
            return null;
        }
        if (!MoneyRules.dispensable(amount)) {
            issues.add(new FieldIssue("monto", "El cajero no puede entregar ese monto"));
            return null;
        }
        return amount;
    }

    private void requireCustomer(String customerId) {
        if (customerId == null || customerId.isBlank()) {
            throw new ApiException(400, "DATOS_INVALIDOS", "El cliente autenticado es obligatorio", List.of(
                    new FieldIssue("X-Cliente-Id", "El encabezado X-Cliente-Id es obligatorio")
            ));
        }
    }

    private ApiException unauthorized() {
        return new ApiException(403, "CUENTA_NO_AUTORIZADA", "La cuenta no está autorizada para este cliente");
    }

    private record ValidatedCreate(String accountNumber, long amount, String documentType, String documentNumber) {
    }
}
