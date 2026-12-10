package com.bancosabana.withdrawals.api;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.reactive.server.WebTestClient;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class WithdrawalPerformanceTest {

    @Autowired
    private WebTestClient webTestClient;

    @Test
    void companyListMeetsLatencyAndSizeBudget() throws Exception {
        for (int i = 0; i < 5; i++) {
            exchange();
        }
        ExecutorService executor = Executors.newFixedThreadPool(20);
        List<Long> durations = Collections.synchronizedList(new ArrayList<>());
        List<Integer> sizes = Collections.synchronizedList(new ArrayList<>());
        CountDownLatch start = new CountDownLatch(1);
        List<Future<?>> futures = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            futures.add(executor.submit(() -> {
                start.await();
                long started = System.nanoTime();
                byte[] body = exchange();
                durations.add((System.nanoTime() - started) / 1_000_000L);
                sizes.add(body.length);
                return null;
            }));
        }
        start.countDown();
        for (Future<?> future : futures) {
            future.get();
        }
        executor.shutdown();
        List<Long> ordered = new ArrayList<>(durations);
        Collections.sort(ordered);
        long p95 = ordered.get((int) Math.ceil(ordered.size() * 0.95) - 1);
        System.out.println("p95-ms=" + p95 + " bytes=" + sizes.stream().mapToInt(Integer::intValue).max().orElse(0));
        assertThat(p95).isLessThanOrEqualTo(200L);
        assertThat(sizes).allMatch(size -> size < 50 * 1024);
    }

    private byte[] exchange() {
        return webTestClient.get()
                .uri("/v1/retiros?cuenta=8800091542")
                .header("X-Cliente-Id", "E-7710")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .returnResult()
                .getResponseBody();
    }
}
