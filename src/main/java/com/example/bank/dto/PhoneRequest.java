package com.example.bank.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Pattern;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PhoneRequest {

    @Schema(example = "79207865432")
    @NotBlank
    @Pattern(regexp = ValidationPatterns.PHONE, message = "must match format 79207865432")
    private String phone;
}
