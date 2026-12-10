package com.bancosabana.withdrawals.api;

import static org.assertj.core.api.Assertions.assertThat;

import com.bancosabana.withdrawals.seed.DataSeeder;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class WithdrawalApiTest {

    @Autowired
    private WebTestClient webTestClient;

    @Autowired
    private DataSeeder dataSeeder;

    @Autowired
    private DatabaseClient databaseClient;

    @Autowired
    private ObjectMapper objectMapper;

    @BeforeEach
    void restoreSeed() {
        dataSeeder.resetPersonData().block();
    }

    @Test
    void listsExampleSummaryForOwnedAccount() {
        webTestClient.get()
                .uri("/v1/retiros?cuenta=2310045581")
                .header("X-Cliente-Id", "P-4101")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.resumen.saldoDisponible").isEqualTo(1_450_000)
                .jsonPath("$.resumen.cupoDisponibleHoy").isEqualTo(1_000_000)
                .jsonPath("$.resumen.ordenesVigentes").isEqualTo(1)
                .jsonPath("$.ordenes[0].id").isEqualTo("RT-2026-0000990")
                .jsonPath("$.ordenes[0].beneficiario.numeroDocumento").isEqualTo("XXXXXX8877")
                .jsonPath("$.ordenes[0].codigo").doesNotExist()
                .jsonPath("$.ordenes[?(@.id=='RT-2026-0000984')].estado").isEqualTo("VENCIDA");
    }

    @Test
    void createsExampleOrderAndReturnsCodeOnce() {
        webTestClient.post()
                .uri("/v1/retiros")
                .header("X-Cliente-Id", "P-4101")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of(
                        "cuenta", "2310045581",
                        "monto", 1_000_000,
                        "beneficiario", Map.of("tipoDocumento", "CC", "numeroDocumento", "1015998877")
                ))
                .exchange()
                .expectStatus().isCreated()
                .expectBody()
                .jsonPath("$.estado").isEqualTo("VIGENTE")
                .jsonPath("$.codigo").value(code -> assertThat(code.toString()).matches("\\d{6}"))
                .jsonPath("$.cuenta").isEqualTo("XXXXXX5581")
                .jsonPath("$.beneficiario.numeroDocumento").isEqualTo("XXXXXX8877")
                .jsonPath("$.saldoDisponible").isEqualTo(450_000)
                .jsonPath("$.cupoDisponibleHoy").isEqualTo(0)
                .jsonPath("$.creadaEn").isEqualTo("2026-12-15T15:00:00Z")
                .jsonPath("$.expiraEn").isEqualTo("2026-12-15T15:30:00Z");

        webTestClient.get()
                .uri("/v1/retiros?cuenta=2310045581")
                .header("X-Cliente-Id", "P-4101")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.ordenes[0].codigo").doesNotExist()
                .jsonPath("$.resumen.saldoDisponible").isEqualTo(450_000);
    }

    @Test
    void rejectsInvalidAmountOnField() {
        webTestClient.post()
                .uri("/v1/retiros")
                .header("X-Cliente-Id", "P-4101")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of(
                        "cuenta", "2310045581",
                        "monto", 30_000,
                        "beneficiario", Map.of("tipoDocumento", "CC", "numeroDocumento", "1015998877")
                ))
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.codigo").isEqualTo("DATOS_INVALIDOS")
                .jsonPath("$.campos[0].campo").isEqualTo("monto");
    }

    @Test
    void rejectsForeignAndUnknownAccountsTheSameWay() {
        webTestClient.get()
                .uri("/v1/retiros?cuenta=2310078820")
                .header("X-Cliente-Id", "P-4101")
                .exchange()
                .expectStatus().isForbidden()
                .expectBody()
                .jsonPath("$.codigo").isEqualTo("CUENTA_NO_AUTORIZADA");

        webTestClient.post()
                .uri("/v1/retiros")
                .header("X-Cliente-Id", "P-4101")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of(
                        "cuenta", "0000000000",
                        "monto", 20_000,
                        "beneficiario", Map.of("tipoDocumento", "CC", "numeroDocumento", "1015998877")
                ))
                .exchange()
                .expectStatus().isForbidden()
                .expectBody()
                .jsonPath("$.codigo").isEqualTo("CUENTA_NO_AUTORIZADA");
    }

    @Test
    void rejectsInactiveAccount() {
        webTestClient.post()
                .uri("/v1/retiros")
                .header("X-Cliente-Id", "P-6303")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of(
                        "cuenta", "2310012267",
                        "monto", 20_000,
                        "beneficiario", Map.of("tipoDocumento", "CC", "numeroDocumento", "52111333")
                ))
                .exchange()
                .expectStatus().isEqualTo(422)
                .expectBody()
                .jsonPath("$.codigo").isEqualTo("CUENTA_NO_DISPONIBLE");
    }

    @Test
    void rejectsInsufficientBalanceDailyCapAndActiveLimit() {
        webTestClient.post()
                .uri("/v1/retiros")
                .header("X-Cliente-Id", "P-5202")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of(
                        "cuenta", "2310078820",
                        "monto", 500_000,
                        "beneficiario", Map.of("tipoDocumento", "CC", "numeroDocumento", "1023456789")
                ))
                .exchange()
                .expectStatus().isEqualTo(422)
                .expectBody()
                .jsonPath("$.codigo").isEqualTo("SALDO_INSUFICIENTE");

        create("P-4101", "2310045599", 20_000).expectStatus().isCreated();
        create("P-4101", "2310045599", 20_000).expectStatus().isCreated();
        create("P-4101", "2310045599", 20_000).expectStatus().isCreated();
        create("P-4101", "2310045599", 20_000)
                .expectStatus().isEqualTo(422)
                .expectBody()
                .jsonPath("$.codigo").isEqualTo("MAXIMO_ORDENES_VIGENTES");

        dataSeeder.resetPersonData().block();
        create("P-4101", "2310045581", 1_000_000).expectStatus().isCreated();
        create("P-4101", "2310045581", 20_000)
                .expectStatus().isEqualTo(422)
                .expectBody()
                .jsonPath("$.codigo").isEqualTo("TOPE_DIARIO_EXCEDIDO");
    }

    @Test
    void rejectsMissingCustomerHeader() {
        webTestClient.get()
                .uri("/v1/retiros?cuenta=2310045581")
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.codigo").isEqualTo("DATOS_INVALIDOS");
    }

    @Test
    void pagesCompanyOrdersWithoutCode() {
        byte[] body = webTestClient.get()
                .uri("/v1/retiros?cuenta=8800091542")
                .header("X-Cliente-Id", "E-7710")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.ordenes.length()").isEqualTo(20)
                .jsonPath("$.siguiente").isNotEmpty()
                .jsonPath("$.ordenes[0].codigo").doesNotExist()
                .returnResult()
                .getResponseBody();
        assertThat(body).isNotNull();
        assertThat(body.length).isLessThan(50 * 1024);
    }

    @Test
    void concurrentCreatesDoNotExceedActiveLimit() {
        List<Integer> statuses = new CopyOnWriteArrayList<>();
        Flux.range(0, 8)
                .flatMap(index -> Mono.fromCallable(() -> create("P-4101", "2310045599", 20_000)
                                .expectBody()
                                .returnResult()
                                .getStatus()
                                .value())
                        .subscribeOn(Schedulers.boundedElastic()), 8)
                .doOnNext(statuses::add)
                .blockLast();

        long created = statuses.stream().filter(status -> status == 201).count();
        assertThat(created).isEqualTo(3);
        assertThat(statuses).hasSize(8);

        webTestClient.get()
                .uri("/v1/retiros?cuenta=2310045599")
                .header("X-Cliente-Id", "P-4101")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.resumen.ordenesVigentes").isEqualTo(3);
    }

    @Test
    void rejectedCreateDoesNotChangeReservation() {
        create("P-4101", "2310045581", 30_000).expectStatus().isBadRequest();

        webTestClient.get()
                .uri("/v1/retiros?cuenta=2310045581")
                .header("X-Cliente-Id", "P-4101")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.resumen.saldoDisponible").isEqualTo(1_450_000)
                .jsonPath("$.resumen.cupoDisponibleHoy").isEqualTo(1_000_000)
                .jsonPath("$.resumen.ordenesVigentes").isEqualTo(1);
    }

    @Test
    void storesCodeAsHashAndOmitsItFromTheList() throws Exception {
        byte[] created = webTestClient.post()
                .uri("/v1/retiros")
                .header("X-Cliente-Id", "P-4101")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of(
                        "cuenta", "2310045599",
                        "monto", 40_000,
                        "beneficiario", Map.of("tipoDocumento", "CC", "numeroDocumento", "79845120")
                ))
                .exchange()
                .expectStatus().isCreated()
                .expectBody()
                .returnResult()
                .getResponseBody();
        JsonNode body = objectMapper.readTree(new String(created, StandardCharsets.UTF_8));
        String id = body.get("id").asText();
        String code = body.get("codigo").asText();

        Map<String, Object> stored = databaseClient.sql("""
                        SELECT code_hash, code_salt
                        FROM withdrawal_order
                        WHERE id = :id
                        """)
                .bind("id", id)
                .fetch()
                .one()
                .block();

        assertThat(stored).isNotNull();
        String hash = String.valueOf(stored.get("code_hash"));
        String salt = String.valueOf(stored.get("code_salt"));
        assertThat(hash).isNotEqualTo(code);
        assertThat(hash).doesNotContain(code);
        assertThat(hash).matches("[0-9a-f]{64}");
        assertThat(salt).isNotEqualTo("seed");
        assertThat(salt).isNotEqualTo(code);

        webTestClient.get()
                .uri("/v1/retiros?cuenta=2310045599")
                .header("X-Cliente-Id", "P-4101")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.ordenes[0].id").isEqualTo(id)
                .jsonPath("$.ordenes[0].codigo").doesNotExist()
                .jsonPath("$.ordenes[0].beneficiario.numeroDocumento").isEqualTo("XXXX5120");
    }

    @Test
    void secondCompanyPageContinuesWithoutRepeatingOrders() throws Exception {
        JsonNode first = readList("/v1/retiros?cuenta=8800091542", "E-7710");
        assertThat(first.get("ordenes")).hasSize(20);
        String cursor = first.get("siguiente").asText();
        Set<String> firstIds = ids(first);

        JsonNode second = readList("/v1/retiros?cuenta=8800091542&cursor=" + cursor, "E-7710");
        assertThat(second.get("ordenes")).hasSize(20);
        Set<String> secondIds = ids(second);
        assertThat(secondIds).doesNotContainAnyElementsOf(firstIds);
        assertThat(second.get("ordenes").get(0).get("codigo")).isNull();
    }

    @Test
    void rejectsInvalidCursor() {
        webTestClient.get()
                .uri("/v1/retiros?cuenta=2310045581&cursor=%%%")
                .header("X-Cliente-Id", "P-4101")
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.codigo").isEqualTo("DATOS_INVALIDOS")
                .jsonPath("$.campos[0].campo").isEqualTo("cursor");
    }

    @Test
    void listsOwnedInactiveAccount() {
        webTestClient.get()
                .uri("/v1/retiros?cuenta=2310012267")
                .header("X-Cliente-Id", "P-6303")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.ordenes[0].id").isEqualTo("RT-2026-0000991")
                .jsonPath("$.ordenes[0].estado").isEqualTo("VENCIDA");
    }

    @Test
    void rejectsBlankCustomerHeader() {
        webTestClient.get()
                .uri("/v1/retiros?cuenta=2310045581")
                .header("X-Cliente-Id", "")
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.codigo").isEqualTo("DATOS_INVALIDOS");
    }

    @Test
    void rejectsDecimalAmount() {
        webTestClient.post()
                .uri("/v1/retiros")
                .header("X-Cliente-Id", "P-4101")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"cuenta\":\"2310045581\",\"monto\":40000.5,\"beneficiario\":{\"tipoDocumento\":\"CC\",\"numeroDocumento\":\"79845120\"}}")
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.codigo").isEqualTo("DATOS_INVALIDOS")
                .jsonPath("$.campos[0].campo").isEqualTo("monto");
    }

    @Test
    void concurrentCreatesDoNotExceedAvailableBalance() {
        List<CreateOutcome> outcomes = concurrentOutcomes("P-4101", "2310045581", 800_000, 4);
        assertThat(outcomes.stream().filter(outcome -> outcome.status() == 201).count()).isEqualTo(1);
        assertThat(outcomes.stream().filter(outcome -> outcome.status() == 422).map(CreateOutcome::code))
                .containsOnly("SALDO_INSUFICIENTE");

        webTestClient.get()
                .uri("/v1/retiros?cuenta=2310045581")
                .header("X-Cliente-Id", "P-4101")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.resumen.saldoDisponible").isEqualTo(650_000)
                .jsonPath("$.resumen.ordenesVigentes").isEqualTo(2);
    }

    @Test
    void concurrentCreatesDoNotExceedDailyCap() {
        List<CreateOutcome> outcomes = concurrentOutcomes("P-4101", "2310045581", 600_000, 4);
        assertThat(outcomes.stream().filter(outcome -> outcome.status() == 201).count()).isEqualTo(1);
        assertThat(outcomes.stream().filter(outcome -> outcome.status() == 422).map(CreateOutcome::code))
                .containsOnly("TOPE_DIARIO_EXCEDIDO");

        webTestClient.get()
                .uri("/v1/retiros?cuenta=2310045581")
                .header("X-Cliente-Id", "P-4101")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.resumen.saldoDisponible").isEqualTo(850_000)
                .jsonPath("$.resumen.cupoDisponibleHoy").isEqualTo(400_000)
                .jsonPath("$.resumen.ordenesVigentes").isEqualTo(2);
    }

    private List<CreateOutcome> concurrentOutcomes(String customerId, String account, int amount, int attempts) {
        List<CreateOutcome> outcomes = new CopyOnWriteArrayList<>();
        Flux.range(0, attempts)
                .flatMap(index -> Mono.fromCallable(() -> {
                            var result = create(customerId, account, amount).expectBody().returnResult();
                            String code = "";
                            byte[] body = result.getResponseBody();
                            if (body != null && result.getStatus().value() != 201) {
                                code = objectMapper.readTree(body).path("codigo").asText("");
                            }
                            return new CreateOutcome(result.getStatus().value(), code);
                        })
                        .subscribeOn(Schedulers.boundedElastic()), attempts)
                .doOnNext(outcomes::add)
                .blockLast();
        return outcomes;
    }

    private JsonNode readList(String uri, String customerId) throws Exception {
        byte[] body = webTestClient.get()
                .uri(uri)
                .header("X-Cliente-Id", customerId)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .returnResult()
                .getResponseBody();
        return objectMapper.readTree(new String(body, StandardCharsets.UTF_8));
    }

    private Set<String> ids(JsonNode page) {
        Set<String> values = new HashSet<>();
        page.get("ordenes").forEach(order -> values.add(order.get("id").asText()));
        return values;
    }

    private record CreateOutcome(int status, String code) {
    }

    private WebTestClient.ResponseSpec create(String customerId, String account, int amount) {
        return webTestClient.post()
                .uri("/v1/retiros")
                .header("X-Cliente-Id", customerId)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of(
                        "cuenta", account,
                        "monto", amount,
                        "beneficiario", Map.of("tipoDocumento", "CC", "numeroDocumento", "79845120")
                ))
                .exchange();
    }
}
