package com.example.bank.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;

import javax.validation.constraints.Pattern;
import javax.validation.constraints.Size;
import java.io.Serializable;
import java.time.LocalDate;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserSearchFilter implements Serializable {

    /** Users born strictly after this date. Format: 01.05.1993 */
    @DateTimeFormat(pattern = "dd.MM.yyyy")
    private LocalDate dateOfBirth;

    @Pattern(regexp = ValidationPatterns.PHONE, message = "must match format 79207865432")
    private String phone;

    /** Name prefix */
    @Size(min = 1, max = 500)
    private String name;

    @Size(max = 200)
    private String email;
}
