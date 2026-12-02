package com.example.bank.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class LoginRequest {

    @Schema(description = "Email or phone", example = "ivan@example.com")
    @NotBlank
    @Size(max = 200)
    private String login;

    @Schema(example = "password123")
    @NotBlank
    @Size(min = 8, max = 500)
    private String password;

    @Override
    public String toString() {
        return "LoginRequest(login=" + login + ")";
    }
}
