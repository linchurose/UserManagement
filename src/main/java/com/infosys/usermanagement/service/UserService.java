package com.infosys.usermanagement.service;

import com.infosys.usermanagement.dto.UserProfileResponse;
import com.infosys.usermanagement.dto.RegisterRequest;

public interface UserService {

    Long registerUser(RegisterRequest registerRequest);
    UserProfileResponse getUserProfile(String username);
}