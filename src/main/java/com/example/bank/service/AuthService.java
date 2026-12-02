package com.example.bank.service;

import com.example.bank.dto.TokenResponse;
import com.example.bank.entity.User;
import com.example.bank.exception.InvalidCredentialsException;
import com.example.bank.repository.UserRepository;
import com.example.bank.security.JwtService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.regex.Pattern;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private static final Pattern PHONE = Pattern.compile("^\\d{11,13}$");

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    /**
     * @param login email or phone
     */
    @Transactional(readOnly = true)
    public TokenResponse login(String login, String password) {
        String normalized = login.trim();
        Optional<User> user = PHONE.matcher(normalized).matches()
                ? userRepository.findByPhone(normalized)
                : userRepository.findByEmail(normalized.toLowerCase());

        // the same error for unknown login and wrong password, so logins can't be enumerated
        if (user.isEmpty() || !passwordEncoder.matches(password, user.get().getPassword())) {
            log.warn("Failed login attempt");
            throw new InvalidCredentialsException();
        }

        Long userId = user.get().getId();
        log.info("User {} logged in", userId);
        return new TokenResponse(jwtService.generateToken(userId), "Bearer", jwtService.getTtl().getSeconds());
    }
}
