package com.example.bank.service;

import com.example.bank.config.CacheConfig;
import com.example.bank.dto.EmailDto;
import com.example.bank.dto.PhoneDto;
import com.example.bank.entity.EmailData;
import com.example.bank.entity.PhoneData;
import com.example.bank.entity.User;
import com.example.bank.exception.BusinessException;
import com.example.bank.exception.ConflictException;
import com.example.bank.exception.NotFoundException;
import com.example.bank.repository.EmailDataRepository;
import com.example.bank.repository.PhoneDataRepository;
import com.example.bank.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Caching;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Every modification locks the user row first, otherwise two parallel deletes
 * could remove the last two emails/phones.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ContactService {

    private final UserRepository userRepository;
    private final EmailDataRepository emailRepository;
    private final PhoneDataRepository phoneRepository;

    @Transactional
    @Caching(evict = {
            @CacheEvict(cacheNames = CacheConfig.USERS, key = "#userId"),
            @CacheEvict(cacheNames = CacheConfig.USER_SEARCH, allEntries = true)})
    public EmailDto addEmail(Long userId, String email) {
        User user = lockUser(userId);
        String normalized = normalizeEmail(email);
        checkEmailIsFree(normalized);

        EmailData data = new EmailData(normalized);
        user.addEmail(data);
        emailRepository.saveAndFlush(data);
        log.info("User {} added email {}", userId, data.getId());
        return new EmailDto(data.getId(), data.getEmail());
    }

    @Transactional
    @Caching(evict = {
            @CacheEvict(cacheNames = CacheConfig.USERS, key = "#userId"),
            @CacheEvict(cacheNames = CacheConfig.USER_SEARCH, allEntries = true)})
    public EmailDto updateEmail(Long userId, Long emailId, String email) {
        lockUser(userId);
        EmailData data = emailRepository.findByIdAndUserId(emailId, userId)
                .orElseThrow(() -> new NotFoundException("Email " + emailId + " not found"));
        String normalized = normalizeEmail(email);
        if (!normalized.equals(data.getEmail())) {
            checkEmailIsFree(normalized);
            data.setEmail(normalized);
            emailRepository.flush();
            log.info("User {} changed email {}", userId, emailId);
        }
        return new EmailDto(data.getId(), data.getEmail());
    }

    @Transactional
    @Caching(evict = {
            @CacheEvict(cacheNames = CacheConfig.USERS, key = "#userId"),
            @CacheEvict(cacheNames = CacheConfig.USER_SEARCH, allEntries = true)})
    public void deleteEmail(Long userId, Long emailId) {
        User user = lockUser(userId);
        EmailData data = emailRepository.findByIdAndUserId(emailId, userId)
                .orElseThrow(() -> new NotFoundException("Email " + emailId + " not found"));
        if (emailRepository.countByUserId(userId) <= 1) {
            throw new BusinessException("User must have at least one email");
        }
        // removed via orphanRemoval
        user.getEmails().remove(data);
        log.info("User {} deleted email {}", userId, emailId);
    }

    @Transactional
    @Caching(evict = {
            @CacheEvict(cacheNames = CacheConfig.USERS, key = "#userId"),
            @CacheEvict(cacheNames = CacheConfig.USER_SEARCH, allEntries = true)})
    public PhoneDto addPhone(Long userId, String phone) {
        User user = lockUser(userId);
        checkPhoneIsFree(phone);

        PhoneData data = new PhoneData(phone);
        user.addPhone(data);
        phoneRepository.saveAndFlush(data);
        log.info("User {} added phone {}", userId, data.getId());
        return new PhoneDto(data.getId(), data.getPhone());
    }

    @Transactional
    @Caching(evict = {
            @CacheEvict(cacheNames = CacheConfig.USERS, key = "#userId"),
            @CacheEvict(cacheNames = CacheConfig.USER_SEARCH, allEntries = true)})
    public PhoneDto updatePhone(Long userId, Long phoneId, String phone) {
        lockUser(userId);
        PhoneData data = phoneRepository.findByIdAndUserId(phoneId, userId)
                .orElseThrow(() -> new NotFoundException("Phone " + phoneId + " not found"));
        if (!phone.equals(data.getPhone())) {
            checkPhoneIsFree(phone);
            data.setPhone(phone);
            phoneRepository.flush();
            log.info("User {} changed phone {}", userId, phoneId);
        }
        return new PhoneDto(data.getId(), data.getPhone());
    }

    @Transactional
    @Caching(evict = {
            @CacheEvict(cacheNames = CacheConfig.USERS, key = "#userId"),
            @CacheEvict(cacheNames = CacheConfig.USER_SEARCH, allEntries = true)})
    public void deletePhone(Long userId, Long phoneId) {
        User user = lockUser(userId);
        PhoneData data = phoneRepository.findByIdAndUserId(phoneId, userId)
                .orElseThrow(() -> new NotFoundException("Phone " + phoneId + " not found"));
        if (phoneRepository.countByUserId(userId) <= 1) {
            throw new BusinessException("User must have at least one phone");
        }
        user.getPhones().remove(data);
        log.info("User {} deleted phone {}", userId, phoneId);
    }

    private User lockUser(Long userId) {
        return userRepository.findByIdForUpdate(userId)
                .orElseThrow(() -> new NotFoundException("User " + userId + " not found"));
    }

    // the unique index is still the final guarantee: a parallel insert of the same value
    // ends up in DataIntegrityViolationException -> 409
    private void checkEmailIsFree(String email) {
        if (emailRepository.existsByEmail(email)) {
            throw new ConflictException("Email is already in use");
        }
    }

    private void checkPhoneIsFree(String phone) {
        if (phoneRepository.existsByPhone(phone)) {
            throw new ConflictException("Phone is already in use");
        }
    }

    private static String normalizeEmail(String email) {
        return email.trim().toLowerCase();
    }
}
