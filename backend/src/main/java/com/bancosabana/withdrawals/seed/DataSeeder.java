package com.bancosabana.withdrawals.seed;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Component
public class DataSeeder implements ApplicationRunner {

    private static final Instant REFERENCE = Instant.parse("2026-12-15T15:00:00Z");

    private final DatabaseClient databaseClient;

    public DataSeeder(DatabaseClient databaseClient) {
        this.databaseClient = databaseClient;
    }

    @Override
    public void run(ApplicationArguments args) {
        seed().block();
    }

    public Mono<Void> seed() {
        return databaseClient.sql("SELECT COUNT(*) AS total FROM account")
                .map((row, metadata) -> {
                    Number total = row.get("total", Number.class);
                    return total == null ? 0L : total.longValue();
                })
                .one()
                .flatMap(total -> total > 0 ? Mono.empty() : load());
    }

    public Mono<Void> resetPersonData() {
        return databaseClient.sql("""
                        DELETE FROM withdrawal_order
                        WHERE account_number IN ('2310045581', '2310045599', '2310078820', '2310012267')
                        """)
                .fetch()
                .rowsUpdated()
                .then(databaseClient.sql("UPDATE order_sequence SET next_value = 992 WHERE sequence_name = 'withdrawal'")
                        .fetch()
                        .rowsUpdated())
                .thenMany(Flux.fromIterable(sampleOrders()).concatMap(this::insertOrder))
                .then();
    }

    private Mono<Void> load() {
        return insertAccount("2310045581", "P-4101", "AHORROS", "ACTIVA", 1_850_000L)
                .then(insertAccount("2310045599", "P-4101", "CORRIENTE", "ACTIVA", 9_300_000L))
                .then(insertAccount("2310078820", "P-5202", "AHORROS", "ACTIVA", 640_000L))
                .then(insertAccount("2310012267", "P-6303", "AHORROS", "EMBARGADA", 5_200_000L))
                .then(insertAccount("8800091542", "E-7710", "CORRIENTE", "ACTIVA", 3_480_000_000L))
                .then(databaseClient.sql("INSERT INTO order_sequence (sequence_name, next_value) VALUES ('withdrawal', 992)")
                        .fetch()
                        .rowsUpdated())
                .thenMany(Flux.fromIterable(sampleOrders()).concatMap(this::insertOrder))
                .then(insertVolume());
    }

    private Mono<Void> insertAccount(String number, String customerId, String type, String status, long balance) {
        return databaseClient.sql("""
                        INSERT INTO account (account_number, customer_id, account_type, status, balance)
                        VALUES (:number, :customerId, :type, :status, :balance)
                        """)
                .bind("number", number)
                .bind("customerId", customerId)
                .bind("type", type)
                .bind("status", status)
                .bind("balance", balance)
                .fetch()
                .rowsUpdated()
                .then();
    }

    private Mono<Void> insertOrder(SeedOrder order) {
        DatabaseClient.GenericExecuteSpec spec = databaseClient.sql("""
                        INSERT INTO withdrawal_order (
                          id, account_number, amount, beneficiary_document_type, beneficiary_document_number,
                          status, created_at, expires_at, collected_at, code_hash, code_salt
                        ) VALUES (
                          :id, :account, :amount, :type, :number, :status, :createdAt, :expiresAt, :collectedAt, 'seed', 'seed'
                        )
                        """)
                .bind("id", order.id())
                .bind("account", order.account())
                .bind("amount", order.amount())
                .bind("type", order.type())
                .bind("number", order.number())
                .bind("status", order.status())
                .bind("createdAt", toLocal(order.createdAt()))
                .bind("expiresAt", toLocal(order.expiresAt()));
        if (order.collectedAt() == null) {
            spec = spec.bindNull("collectedAt", LocalDateTime.class);
        } else {
            spec = spec.bind("collectedAt", toLocal(order.collectedAt()));
        }
        return spec.fetch().rowsUpdated().then();
    }

    private Mono<Void> insertVolume() {
        return Flux.range(0, 42_000)
                .buffer(200)
                .concatMap(this::insertVolumeBatch)
                .then();
    }

    private Mono<Void> insertVolumeBatch(java.util.List<Integer> indexes) {
        StringBuilder sql = new StringBuilder("""
                INSERT INTO withdrawal_order (
                  id, account_number, amount, beneficiary_document_type, beneficiary_document_number,
                  status, created_at, expires_at, collected_at, code_hash, code_salt
                ) VALUES
                """);
        for (int i = 0; i < indexes.size(); i++) {
            if (i > 0) {
                sql.append(',');
            }
            sql.append("(:id").append(i)
                    .append(", '8800091542', :amount").append(i)
                    .append(", 'CC', '1023456789', :status").append(i)
                    .append(", :created").append(i)
                    .append(", :expires").append(i)
                    .append(", :collected").append(i)
                    .append(", 'seed', 'seed')");
        }
        DatabaseClient.GenericExecuteSpec spec = databaseClient.sql(sql.toString());
        for (int i = 0; i < indexes.size(); i++) {
            SeedOrder order = volumeOrder(indexes.get(i));
            spec = spec.bind("id" + i, order.id())
                    .bind("amount" + i, order.amount())
                    .bind("status" + i, order.status())
                    .bind("created" + i, toLocal(order.createdAt()))
                    .bind("expires" + i, toLocal(order.expiresAt()));
            if (order.collectedAt() == null) {
                spec = spec.bindNull("collected" + i, LocalDateTime.class);
            } else {
                spec = spec.bind("collected" + i, toLocal(order.collectedAt()));
            }
        }
        return spec.fetch().rowsUpdated().then();
    }

    private SeedOrder volumeOrder(int index) {
        Instant createdAt = REFERENCE.minus(index % (29 * 24 * 60L) + 40L, ChronoUnit.MINUTES);
        Instant expiresAt = createdAt.plus(30, ChronoUnit.MINUTES);
        long amount = 20_000L + (index % 8) * 10_000L;
        if (amount == 30_000L) {
            amount = 40_000L;
        }
        String status;
        Instant collectedAt = null;
        if (index < 12) {
            createdAt = REFERENCE.minus(10 + index, ChronoUnit.MINUTES);
            expiresAt = createdAt.plus(30, ChronoUnit.MINUTES);
            status = "VIGENTE";
            amount = 20_000L;
        } else if (index % 11 == 0) {
            status = "ANULADA";
        } else if (index % 7 == 0) {
            status = "VENCIDA";
        } else {
            status = "COBRADA";
            collectedAt = createdAt.plus(12, ChronoUnit.MINUTES);
        }
        String id = "RT-2026-" + String.format("%07d", 5_000_000 + index);
        return new SeedOrder(id, "8800091542", amount, "CC", "1023456789", status, createdAt, expiresAt, collectedAt);
    }

    private java.util.List<SeedOrder> sampleOrders() {
        return java.util.List.of(
                order("RT-2026-0000975", "2310078820", 200_000L, "CC", "1023456789", "COBRADA", "2026-12-15T04:50:00Z", "2026-12-15T05:20:00Z", "2026-12-15T05:08:00Z"),
                order("RT-2026-0000977", "2310045581", 300_000L, "CC", "79845120", "COBRADA", "2026-12-15T03:40:05Z", "2026-12-15T04:10:05Z", "2026-12-15T03:52:31Z"),
                order("RT-2026-0000979", "2310078820", 100_000L, "CE", "4471203", "VIGENTE", "2026-12-15T14:40:00Z", "2026-12-15T15:10:00Z", null),
                order("RT-2026-0000981", "2310045581", 600_000L, "CC", "1015998877", "COBRADA", "2026-12-15T13:05:12Z", "2026-12-15T13:35:12Z", "2026-12-15T13:21:40Z"),
                order("RT-2026-0000982", "2310078820", 80_000L, "CC", "1023456789", "VIGENTE", "2026-12-15T14:15:00Z", "2026-12-15T14:45:00Z", null),
                order("RT-2026-0000984", "2310045581", 250_000L, "CC", "79845120", "VIGENTE", "2026-12-15T14:10:00Z", "2026-12-15T14:40:00Z", null),
                order("RT-2026-0000986", "2310045581", 500_000L, "CC", "1015998877", "ANULADA", "2026-12-15T12:30:00Z", "2026-12-15T13:00:00Z", null),
                order("RT-2026-0000988", "2310078820", 120_000L, "CC", "1023456789", "VIGENTE", "2026-12-15T14:52:10Z", "2026-12-15T15:22:10Z", null),
                order("RT-2026-0000990", "2310045581", 400_000L, "CC", "1015998877", "VIGENTE", "2026-12-15T14:48:30Z", "2026-12-15T15:18:30Z", null),
                order("RT-2026-0000991", "2310012267", 60_000L, "CC", "52111333", "VENCIDA", "2026-12-14T20:00:00Z", "2026-12-14T20:30:00Z", null)
        );
    }

    private SeedOrder order(
            String id,
            String account,
            long amount,
            String type,
            String number,
            String status,
            String createdAt,
            String expiresAt,
            String collectedAt
    ) {
        return new SeedOrder(
                id,
                account,
                amount,
                type,
                number,
                status,
                Instant.parse(createdAt),
                Instant.parse(expiresAt),
                collectedAt == null ? null : Instant.parse(collectedAt)
        );
    }

    private static LocalDateTime toLocal(Instant instant) {
        return LocalDateTime.ofInstant(instant, ZoneOffset.UTC);
    }

    private record SeedOrder(
            String id,
            String account,
            long amount,
            String type,
            String number,
            String status,
            Instant createdAt,
            Instant expiresAt,
            Instant collectedAt
    ) {
    }
}
