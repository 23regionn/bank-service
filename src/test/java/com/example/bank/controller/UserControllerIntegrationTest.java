package com.example.bank.controller;

import com.example.bank.AbstractIntegrationTest;
import com.example.bank.TestDataFactory;
import com.example.bank.entity.User;
import com.example.bank.security.JwtService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;
import java.util.UUID;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
class UserControllerIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private TestDataFactory testData;
    @Autowired
    private JwtService jwtService;

    @Test
    void searchesByNamePrefixAndDateOfBirth() throws Exception {
        String prefix = "Zz" + UUID.randomUUID().toString().substring(0, 8);
        User young = testData.createUser(prefix + " Young", LocalDate.of(2001, 3, 10), BigDecimal.ONE);
        testData.createUser(prefix + " Old", LocalDate.of(1970, 3, 10), BigDecimal.ONE);
        testData.createUser("Other " + prefix, LocalDate.of(2001, 3, 10), BigDecimal.ONE);

        mockMvc.perform(get("/api/v1/users")
                        .header("Authorization", bearer(young))
                        .param("name", prefix)
                        .param("dateOfBirth", "01.01.2000"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].id").value(young.getId()))
                .andExpect(jsonPath("$.content[0].dateOfBirth").value("10.03.2001"));
    }

    @Test
    void searchesByExactEmailAndPhoneWithPagination() throws Exception {
        User user = testData.createUser(BigDecimal.ONE);
        String email = user.getEmails().iterator().next().getEmail();
        String phone = user.getPhones().iterator().next().getPhone();

        mockMvc.perform(get("/api/v1/users").header("Authorization", bearer(user)).param("email", email))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].id").value(user.getId()));

        mockMvc.perform(get("/api/v1/users").header("Authorization", bearer(user)).param("phone", phone))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(user.getId()));

        mockMvc.perform(get("/api/v1/users").header("Authorization", bearer(user))
                        .param("email", email.substring(0, email.length() - 1)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0));

        mockMvc.perform(get("/api/v1/users").header("Authorization", bearer(user))
                        .param("page", "0").param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(2)))
                .andExpect(jsonPath("$.size").value(2));
    }

    @Test
    void rejectsInvalidSearchParams() throws Exception {
        User user = testData.createUser(BigDecimal.ONE);

        mockMvc.perform(get("/api/v1/users").header("Authorization", bearer(user)).param("size", "1000"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/v1/users").header("Authorization", bearer(user)).param("dateOfBirth", "1990-01-01"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/v1/users").header("Authorization", bearer(user)).param("phone", "+7-920"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void managesOwnEmails() throws Exception {
        User user = testData.createUser(BigDecimal.ONE);
        Long existingEmailId = user.getEmails().iterator().next().getId();
        String newEmail = "new-" + UUID.randomUUID() + "@test.com";

        String created = mockMvc.perform(post("/api/v1/users/me/emails")
                        .header("Authorization", bearer(user))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", newEmail.toUpperCase()))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value(newEmail))
                .andReturn().getResponse().getContentAsString();
        long newEmailId = objectMapper.readTree(created).get("id").asLong();

        mockMvc.perform(get("/api/v1/users/me").header("Authorization", bearer(user)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.emails", hasSize(2)));

        mockMvc.perform(delete("/api/v1/users/me/emails/{id}", existingEmailId).header("Authorization", bearer(user)))
                .andExpect(status().isNoContent());

        // the last email can't be removed
        mockMvc.perform(delete("/api/v1/users/me/emails/{id}", newEmailId).header("Authorization", bearer(user)))
                .andExpect(status().isUnprocessableEntity());

        mockMvc.perform(get("/api/v1/users/me").header("Authorization", bearer(user)))
                .andExpect(jsonPath("$.emails", hasSize(1)))
                .andExpect(jsonPath("$.emails[0].email").value(newEmail));
    }

    @Test
    void cannotTakeEmailOrPhoneOfAnotherUser() throws Exception {
        User user = testData.createUser(BigDecimal.ONE);
        User other = testData.createUser(BigDecimal.ONE);

        mockMvc.perform(post("/api/v1/users/me/emails")
                        .header("Authorization", bearer(user))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", other.getEmails().iterator().next().getEmail()))))
                .andExpect(status().isConflict());

        mockMvc.perform(put("/api/v1/users/me/phones/{id}", user.getPhones().iterator().next().getId())
                        .header("Authorization", bearer(user))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("phone", other.getPhones().iterator().next().getPhone()))))
                .andExpect(status().isConflict());
    }

    @Test
    void cannotModifyContactsOfAnotherUser() throws Exception {
        User user = testData.createUser(BigDecimal.ONE);
        User other = testData.createUser(BigDecimal.ONE);

        mockMvc.perform(delete("/api/v1/users/me/phones/{id}", other.getPhones().iterator().next().getId())
                        .header("Authorization", bearer(user)))
                .andExpect(status().isNotFound());
    }

    private String bearer(User user) {
        return "Bearer " + jwtService.generateToken(user.getId());
    }

    private String json(Object body) throws Exception {
        return objectMapper.writeValueAsString(body);
    }
}
