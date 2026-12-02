package com.example.bank;

import com.example.bank.entity.Account;
import com.example.bank.entity.EmailData;
import com.example.bank.entity.PhoneData;
import com.example.bank.entity.User;
import com.example.bank.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Users are not created through the API, so tests create them directly via DAO.
 */
@Component
public class TestDataFactory {

    public static final String PASSWORD = "password123";

    private static final AtomicLong SEQ = new AtomicLong(System.currentTimeMillis() % 1_000_000_000L);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public TestDataFactory(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public User createUser(String name, LocalDate dateOfBirth, BigDecimal balance) {
        long n = SEQ.incrementAndGet();
        User user = new User();
        user.setName(name);
        user.setDateOfBirth(dateOfBirth);
        user.setPassword(passwordEncoder.encode(PASSWORD));
        user.setAccount(new Account(balance));
        user.addEmail(new EmailData("user" + n + "@test.com"));
        user.addPhone(new PhoneData("7" + String.format("%010d", n)));
        return userRepository.save(user);
    }

    public User createUser(BigDecimal balance) {
        return createUser("Test User", LocalDate.of(1990, 1, 1), balance);
    }
}
