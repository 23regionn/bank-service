package com.example.bank.controller;

import com.example.bank.dto.EmailDto;
import com.example.bank.dto.EmailRequest;
import com.example.bank.dto.PhoneDto;
import com.example.bank.dto.PhoneRequest;
import com.example.bank.service.ContactService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;

@Tag(name = "Current user contacts")
@RestController
@RequestMapping("/api/v1/users/me")
@RequiredArgsConstructor
public class ContactController {

    private final ContactService contactService;

    @Operation(summary = "Add email")
    @PostMapping("/emails")
    @ResponseStatus(HttpStatus.CREATED)
    public EmailDto addEmail(@AuthenticationPrincipal Long userId, @Valid @RequestBody EmailRequest request) {
        return contactService.addEmail(userId, request.getEmail());
    }

    @Operation(summary = "Change email")
    @PutMapping("/emails/{emailId}")
    public EmailDto updateEmail(@AuthenticationPrincipal Long userId,
                                @PathVariable Long emailId,
                                @Valid @RequestBody EmailRequest request) {
        return contactService.updateEmail(userId, emailId, request.getEmail());
    }

    @Operation(summary = "Delete email")
    @DeleteMapping("/emails/{emailId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteEmail(@AuthenticationPrincipal Long userId, @PathVariable Long emailId) {
        contactService.deleteEmail(userId, emailId);
    }

    @Operation(summary = "Add phone")
    @PostMapping("/phones")
    @ResponseStatus(HttpStatus.CREATED)
    public PhoneDto addPhone(@AuthenticationPrincipal Long userId, @Valid @RequestBody PhoneRequest request) {
        return contactService.addPhone(userId, request.getPhone());
    }

    @Operation(summary = "Change phone")
    @PutMapping("/phones/{phoneId}")
    public PhoneDto updatePhone(@AuthenticationPrincipal Long userId,
                                @PathVariable Long phoneId,
                                @Valid @RequestBody PhoneRequest request) {
        return contactService.updatePhone(userId, phoneId, request.getPhone());
    }

    @Operation(summary = "Delete phone")
    @DeleteMapping("/phones/{phoneId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deletePhone(@AuthenticationPrincipal Long userId, @PathVariable Long phoneId) {
        contactService.deletePhone(userId, phoneId);
    }
}
