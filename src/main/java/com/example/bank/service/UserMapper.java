package com.example.bank.service;

import com.example.bank.dto.EmailDto;
import com.example.bank.dto.PhoneDto;
import com.example.bank.dto.UserDto;
import com.example.bank.entity.User;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.stream.Collectors;

@Component
public class UserMapper {

    public UserDto toDto(User user) {
        return new UserDto(
                user.getId(),
                user.getName(),
                user.getDateOfBirth(),
                user.getEmails().stream()
                        .map(e -> new EmailDto(e.getId(), e.getEmail()))
                        .sorted(Comparator.comparing(EmailDto::getId))
                        .collect(Collectors.toList()),
                user.getPhones().stream()
                        .map(p -> new PhoneDto(p.getId(), p.getPhone()))
                        .sorted(Comparator.comparing(PhoneDto::getId))
                        .collect(Collectors.toList()));
    }
}
