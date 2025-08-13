package com.infosys.usermanagement.controller;

import com.infosys.usermanagement.dto.ApiResponse;
import com.infosys.usermanagement.dto.RegisterResponse;
import com.infosys.usermanagement.dto.UserProfileResponse;
import com.infosys.usermanagement.dto.RegisterRequest;
import com.infosys.usermanagement.service.UserService;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/user")
@Slf4j
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }


    /**
     * UC001: UC001: User Registration
     * Success -> 201 Created + message
     */
    @PostMapping("/register")
    public ResponseEntity<RegisterResponse> register(@Valid @RequestBody RegisterRequest registerRequest) {
        Long id = userService.registerUser(registerRequest);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new RegisterResponse(id, "User registered successfully"));
    }

    /**
     * UC002: Retrieve User Profile Data
     */
    // UC002: Profile (cached)
    @GetMapping("/profile")
    public ResponseEntity<UserProfileResponse> profile(Authentication auth) {

        org.slf4j.LoggerFactory.getLogger(getClass())
                .info("Profile requested. Authenticated as: {}", auth.getName());

        // Ideally return the profile for the authenticated principal's username
        var profile = userService.getUserProfile(auth.getName());

        log.info("Profile fetched: {}", profile);

        return ResponseEntity.ok(profile);
    }
}