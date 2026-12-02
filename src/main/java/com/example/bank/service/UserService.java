package com.example.bank.service;

import com.example.bank.config.CacheConfig;
import com.example.bank.dto.PageResponse;
import com.example.bank.dto.UserDto;
import com.example.bank.dto.UserSearchFilter;
import com.example.bank.entity.User;
import com.example.bank.exception.NotFoundException;
import com.example.bank.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import static com.example.bank.repository.UserSpecifications.bornAfter;
import static com.example.bank.repository.UserSpecifications.hasEmail;
import static com.example.bank.repository.UserSpecifications.hasPhone;
import static com.example.bank.repository.UserSpecifications.nameStartsWith;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final UserMapper userMapper;

    @Cacheable(cacheNames = CacheConfig.USERS, key = "#userId")
    @Transactional(readOnly = true)
    public UserDto getById(Long userId) {
        return userRepository.findById(userId)
                .map(userMapper::toDto)
                .orElseThrow(() -> new NotFoundException("User " + userId + " not found"));
    }

    @Cacheable(cacheNames = CacheConfig.USER_SEARCH)
    @Transactional(readOnly = true)
    public PageResponse<UserDto> search(UserSearchFilter filter, int page, int size) {
        String email = filter.getEmail() == null ? null : filter.getEmail().trim().toLowerCase();
        Specification<User> spec = Specification.where(bornAfter(filter.getDateOfBirth()))
                .and(nameStartsWith(filter.getName()))
                .and(hasEmail(email))
                .and(hasPhone(filter.getPhone()));

        Page<User> result = userRepository.findAll(spec, PageRequest.of(page, size, Sort.by("id")));
        return PageResponse.of(result, userMapper::toDto);
    }
}
