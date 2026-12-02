package com.example.bank.controller;

import com.example.bank.dto.PageResponse;
import com.example.bank.dto.UserDto;
import com.example.bank.dto.UserSearchFilter;
import com.example.bank.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springdoc.api.annotations.ParameterObject;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import javax.validation.constraints.Max;
import javax.validation.constraints.Min;

@Tag(name = "Users")
@Validated
@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @Operation(summary = "Search users",
            description = "dateOfBirth (dd.MM.yyyy) - born after the date; name - prefix; phone, email - exact match")
    @GetMapping
    public PageResponse<UserDto> search(@Valid @ParameterObject UserSearchFilter filter,
                                        @RequestParam(defaultValue = "0") @Min(0) int page,
                                        @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return userService.search(filter, page, size);
    }

    @Operation(summary = "Current user")
    @GetMapping("/me")
    public UserDto me(@AuthenticationPrincipal Long userId) {
        return userService.getById(userId);
    }

    @Operation(summary = "User by id")
    @GetMapping("/{id}")
    public UserDto getById(@PathVariable Long id) {
        return userService.getById(id);
    }
}
