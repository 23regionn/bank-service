package com.example.bank.repository;

import com.example.bank.entity.EmailData;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface EmailDataRepository extends JpaRepository<EmailData, Long> {

    boolean existsByEmail(String email);

    Optional<EmailData> findByIdAndUserId(Long id, Long userId);

    long countByUserId(Long userId);
}
