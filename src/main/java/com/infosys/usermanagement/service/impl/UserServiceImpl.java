package com.infosys.usermanagement.service.impl;

import com.infosys.usermanagement.dto.RegisterRequest;
import com.infosys.usermanagement.dto.UserProfileResponse;
import com.infosys.usermanagement.entity.User;
import com.infosys.usermanagement.exception.UserNotFoundException;
import com.infosys.usermanagement.exception.UsernameConflictException;
import com.infosys.usermanagement.repository.UserRepository;
import com.infosys.usermanagement.service.UserService;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.dao.DataAccessException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Slf4j
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder encoder;
    public static final String PROFILES_CACHE = "profiles";

    public UserServiceImpl(UserRepository userRepository, PasswordEncoder encoder) {
        this.userRepository = userRepository;
        this.encoder = encoder;
    }

    @Override
    @Transactional
    @CacheEvict(value = PROFILES_CACHE, allEntries = true)
    public Long registerUser(RegisterRequest registerRequest) {

        log.info("Attempting to register user with username: {}", registerRequest.username());

        if (userRepository.existsByUsername(registerRequest.username())) {
            log.warn("Registration failed — duplicate username: {}", registerRequest.username());
            throw new UsernameConflictException("Username already exists");
        }

        try {
            var entity = User.builder()
                    .username(registerRequest.username())
                    .passwordHash(encoder.encode(registerRequest.password()))
                    .email(registerRequest.email())
                    .build();
            var savedId = userRepository.save(entity).getId();

            log.info("User registered successfully — username: {}, id: {}", registerRequest.username(), savedId);
            return savedId;
        } catch (DataAccessException dae) {
            log.error("Database error during registration for username: {}", registerRequest.username(), dae);
            throw dae;
        }
    }


    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = PROFILES_CACHE, key = "#username")
    public UserProfileResponse getUserProfile(String username) {
        var user = userRepository.findByUsername(username)
                .orElseThrow(() -> new UserNotFoundException("User not found"));
        return new UserProfileResponse(user.getId(), user.getUsername(), user.getEmail(), user.getCreatedAt(), user.getUpdatedAt());
    }
}