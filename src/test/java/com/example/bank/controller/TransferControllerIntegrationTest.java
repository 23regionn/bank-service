package com.example.bank.controller;

import com.example.bank.AbstractIntegrationTest;
import com.example.bank.TestDataFactory;
import com.example.bank.entity.User;
import com.example.bank.repository.AccountRepository;
import com.example.bank.security.JwtService;
import com.example.bank.service.TransferService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
class TransferControllerIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private TestDataFactory testData;
    @Autowired
    private AccountRepository accountRepository;
    @Autowired
    private TransferService transferService;
    @Autowired
    private JwtService jwtService;

    @Test
    void transfersMoneyUsingTokenObtainedByLogin() throws Exception {
        User sender = testData.createUser(new BigDecimal("100.00"));
        User recipient = testData.createUser(new BigDecimal("5.00"));
        String token = login(sender.getEmails().iterator().next().getEmail());

        mockMvc.perform(post("/api/v1/account/transfers")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("toUserId", recipient.getId(), "value", "40.50"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fromUserId").value(sender.getId()))
                .andExpect(jsonPath("$.toUserId").value(recipient.getId()))
                .andExpect(jsonPath("$.amount").value(40.50))
                .andExpect(jsonPath("$.balance").value(59.50));

        assertThat(balanceOf(sender)).isEqualByComparingTo("59.50");
        assertThat(balanceOf(recipient)).isEqualByComparingTo("45.50");

        mockMvc.perform(get("/api/v1/account/balance").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(59.50));
    }

    @Test
    void loginByPhoneWorks() throws Exception {
        User user = testData.createUser(BigDecimal.TEN);
        String token = login(user.getPhones().iterator().next().getPhone());
        assertThat(jwtService.extractUserId(token)).isEqualTo(user.getId());
    }

    @Test
    void rejectsTransferWithInsufficientFunds() throws Exception {
        User sender = testData.createUser(new BigDecimal("10.00"));
        User recipient = testData.createUser(BigDecimal.ZERO);

        mockMvc.perform(post("/api/v1/account/transfers")
                        .header("Authorization", bearer(sender))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("toUserId", recipient.getId(), "value", "10.01"))))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value("Insufficient funds"));

        assertThat(balanceOf(sender)).isEqualByComparingTo("10.00");
        assertThat(balanceOf(recipient)).isEqualByComparingTo("0.00");
    }

    @Test
    void rejectsTransferToSelf() throws Exception {
        User sender = testData.createUser(BigDecimal.TEN);

        mockMvc.perform(post("/api/v1/account/transfers")
                        .header("Authorization", bearer(sender))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("toUserId", sender.getId(), "value", "1"))))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void rejectsTransferToUnknownUser() throws Exception {
        User sender = testData.createUser(BigDecimal.TEN);

        mockMvc.perform(post("/api/v1/account/transfers")
                        .header("Authorization", bearer(sender))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("toUserId", Long.MAX_VALUE, "value", "1"))))
                .andExpect(status().isNotFound());

        assertThat(balanceOf(sender)).isEqualByComparingTo("10.00");
    }

    @Test
    void validatesRequestBody() throws Exception {
        User sender = testData.createUser(BigDecimal.TEN);

        mockMvc.perform(post("/api/v1/account/transfers")
                        .header("Authorization", bearer(sender))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("toUserId", 2, "value", "-5"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details[0]").value(org.hamcrest.Matchers.startsWith("value")));

        mockMvc.perform(post("/api/v1/account/transfers")
                        .header("Authorization", bearer(sender))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("toUserId", 2, "value", "1.001"))))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/v1/account/transfers")
                        .header("Authorization", bearer(sender))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"value\": 1}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void requiresAuthentication() throws Exception {
        mockMvc.perform(post("/api/v1/account/transfers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("toUserId", 1, "value", "1"))))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/v1/account/transfers")
                        .header("Authorization", "Bearer not-a-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("toUserId", 1, "value", "1"))))
                .andExpect(status().isUnauthorized());
    }

    /**
     * Many parallel transfers in both directions: no deadlocks, no lost updates,
     * total amount of money is preserved and no balance goes below zero.
     */
    @Test
    void parallelTransfersKeepBalancesConsistent() throws Exception {
        User a = testData.createUser(new BigDecimal("100.00"));
        User b = testData.createUser(new BigDecimal("100.00"));
        int threads = 16;
        int transfersPerThread = 20;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch start = new CountDownLatch(1);
        List<Callable<Integer>> tasks = new ArrayList<>();
        for (int i = 0; i < threads; i++) {
            boolean forward = i % 2 == 0;
            tasks.add(() -> {
                start.await();
                int succeeded = 0;
                for (int j = 0; j < transfersPerThread; j++) {
                    try {
                        if (forward) {
                            transferService.transfer(a.getId(), b.getId(), new BigDecimal("7.00"));
                        } else {
                            transferService.transfer(b.getId(), a.getId(), new BigDecimal("7.00"));
                        }
                        succeeded++;
                    } catch (com.example.bank.exception.InsufficientFundsException ignored) {
                        // expected when one side is drained
                    }
                }
                return succeeded;
            });
        }

        List<Future<Integer>> futures = new ArrayList<>();
        for (Callable<Integer> task : tasks) {
            futures.add(pool.submit(task));
        }
        start.countDown();
        int succeeded = 0;
        for (Future<Integer> future : futures) {
            succeeded += future.get(60, TimeUnit.SECONDS);
        }
        pool.shutdown();

        BigDecimal balanceA = balanceOf(a);
        BigDecimal balanceB = balanceOf(b);
        assertThat(succeeded).isPositive();
        assertThat(balanceA).isGreaterThanOrEqualTo(BigDecimal.ZERO);
        assertThat(balanceB).isGreaterThanOrEqualTo(BigDecimal.ZERO);
        assertThat(balanceA.add(balanceB)).isEqualByComparingTo("200.00");
    }

    private String login(String login) throws Exception {
        String response = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("login", login, "password", TestDataFactory.PASSWORD))))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).get("accessToken").asText();
    }

    private String bearer(User user) {
        return "Bearer " + jwtService.generateToken(user.getId());
    }

    private BigDecimal balanceOf(User user) {
        return accountRepository.findByUserId(user.getId()).orElseThrow().getBalance();
    }

    private String json(Object body) throws Exception {
        return objectMapper.writeValueAsString(body);
    }
}
