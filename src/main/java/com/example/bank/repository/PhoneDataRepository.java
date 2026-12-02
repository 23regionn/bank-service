package com.example.bank.repository;

import com.example.bank.entity.PhoneData;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PhoneDataRepository extends JpaRepository<PhoneData, Long> {

    boolean existsByPhone(String phone);

    Optional<PhoneData> findByIdAndUserId(Long id, Long userId);

    long countByUserId(Long userId);
}
