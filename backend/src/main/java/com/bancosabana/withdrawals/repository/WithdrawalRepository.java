package com.bancosabana.withdrawals.repository;

import com.bancosabana.withdrawals.domain.Account;
import com.bancosabana.withdrawals.service.CursorCodec;
import io.r2dbc.spi.Row;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Repository
public class WithdrawalRepository {

    private final DatabaseClient databaseClient;

    public WithdrawalRepository(DatabaseClient databaseClient) {
        this.databaseClient = databaseClient;
    }

    public Mono<Account> findAccount(String accountNumber) {
        return databaseClient.sql("""
                        SELECT account_number, customer_id, account_type, status, balance
                        FROM account
                        WHERE account_number = :accountNumber
                        """)
                .bind("accountNumber", accountNumber)
                .map((row, metadata) -> mapAccount(row))
                .one();
    }

    public Mono<Account> lockAccount(String accountNumber) {
        return databaseClient.sql("""
                        SELECT account_number, customer_id, account_type, status, balance
                        FROM account
                        WHERE account_number = :accountNumber
                        FOR UPDATE
                        """)
                .bind("accountNumber", accountNumber)
                .map((row, metadata) -> mapAccount(row))
                .one();
    }

    public Mono<AccountSummary> summarize(String accountNumber, Instant now, Instant dayStart, Instant dayEnd) {
        return databaseClient.sql("""
                        SELECT
                          COALESCE(SUM(CASE WHEN status = 'VIGENTE' AND expires_at > :now THEN amount ELSE 0 END), 0) AS reserved_amount,
                          COALESCE(SUM(CASE WHEN status = 'VIGENTE' AND expires_at > :now THEN 1 ELSE 0 END), 0) AS active_count,
                          COALESCE(SUM(CASE
                            WHEN created_at >= :dayStart AND created_at < :dayEnd
                              AND (status = 'COBRADA' OR (status = 'VIGENTE' AND expires_at > :now))
                            THEN amount ELSE 0 END), 0) AS daily_usage
                        FROM withdrawal_order
                        WHERE account_number = :accountNumber
                        """)
                .bind("now", toLocal(now))
                .bind("dayStart", toLocal(dayStart))
                .bind("dayEnd", toLocal(dayEnd))
                .bind("accountNumber", accountNumber)
                .map((row, metadata) -> new AccountSummary(
                        number(row, "reserved_amount"),
                        number(row, "active_count"),
                        number(row, "daily_usage")
                ))
                .one();
    }

    public Flux<StoredOrder> page(String accountNumber, Instant from, CursorCodec.Cursor cursor, int limit) {
        if (cursor == null) {
            return databaseClient.sql("""
                            SELECT id, account_number, amount, beneficiary_document_type, beneficiary_document_number,
                                   status, created_at, expires_at, collected_at
                            FROM withdrawal_order
                            WHERE account_number = :accountNumber
                              AND created_at >= :from
                            ORDER BY created_at DESC, id DESC
                            LIMIT :limit
                            """)
                    .bind("accountNumber", accountNumber)
                    .bind("from", toLocal(from))
                    .bind("limit", limit)
                    .map((row, metadata) -> mapOrder(row))
                    .all();
        }
        return databaseClient.sql("""
                        SELECT id, account_number, amount, beneficiary_document_type, beneficiary_document_number,
                               status, created_at, expires_at, collected_at
                        FROM withdrawal_order
                        WHERE account_number = :accountNumber
                          AND created_at >= :from
                          AND (created_at < :cursorCreated OR (created_at = :cursorCreated AND id < :cursorId))
                        ORDER BY created_at DESC, id DESC
                        LIMIT :limit
                        """)
                .bind("accountNumber", accountNumber)
                .bind("from", toLocal(from))
                .bind("cursorCreated", toLocal(cursor.createdAt()))
                .bind("cursorId", cursor.id())
                .bind("limit", limit)
                .map((row, metadata) -> mapOrder(row))
                .all();
    }

    public Mono<Long> nextSequence() {
        return databaseClient.sql("""
                        SELECT next_value
                        FROM order_sequence
                        WHERE sequence_name = 'withdrawal'
                        FOR UPDATE
                        """)
                .map((row, metadata) -> number(row, "next_value"))
                .one()
                .flatMap(current -> databaseClient.sql("""
                                UPDATE order_sequence
                                SET next_value = :nextValue
                                WHERE sequence_name = 'withdrawal'
                                """)
                        .bind("nextValue", current + 1)
                        .fetch()
                        .rowsUpdated()
                        .thenReturn(current));
    }

    public Mono<Void> insertOrder(
            String id,
            String accountNumber,
            long amount,
            String documentType,
            String documentNumber,
            Instant createdAt,
            Instant expiresAt,
            String codeHash,
            String codeSalt
    ) {
        return databaseClient.sql("""
                        INSERT INTO withdrawal_order (
                          id, account_number, amount, beneficiary_document_type, beneficiary_document_number,
                          status, created_at, expires_at, collected_at, code_hash, code_salt
                        ) VALUES (
                          :id, :accountNumber, :amount, :documentType, :documentNumber,
                          'VIGENTE', :createdAt, :expiresAt, NULL, :codeHash, :codeSalt
                        )
                        """)
                .bind("id", id)
                .bind("accountNumber", accountNumber)
                .bind("amount", amount)
                .bind("documentType", documentType)
                .bind("documentNumber", documentNumber)
                .bind("createdAt", toLocal(createdAt))
                .bind("expiresAt", toLocal(expiresAt))
                .bind("codeHash", codeHash)
                .bind("codeSalt", codeSalt)
                .fetch()
                .rowsUpdated()
                .then();
    }

    private Account mapAccount(Row row) {
        return new Account(
                row.get("account_number", String.class),
                row.get("customer_id", String.class),
                row.get("account_type", String.class),
                row.get("status", String.class),
                number(row, "balance")
        );
    }

    private StoredOrder mapOrder(Row row) {
        return new StoredOrder(
                row.get("id", String.class),
                row.get("account_number", String.class),
                number(row, "amount"),
                row.get("beneficiary_document_type", String.class),
                row.get("beneficiary_document_number", String.class),
                row.get("status", String.class),
                toInstant(row.get("created_at", LocalDateTime.class)),
                toInstant(row.get("expires_at", LocalDateTime.class)),
                toInstant(row.get("collected_at", LocalDateTime.class))
        );
    }

    private static long number(Row row, String column) {
        Number value = row.get(column, Number.class);
        return value == null ? 0L : value.longValue();
    }

    private static LocalDateTime toLocal(Instant instant) {
        return LocalDateTime.ofInstant(instant, ZoneOffset.UTC);
    }

    private static Instant toInstant(LocalDateTime value) {
        return value == null ? null : value.toInstant(ZoneOffset.UTC);
    }
}
