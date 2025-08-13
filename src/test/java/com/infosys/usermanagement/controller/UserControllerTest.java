package com.infosys.usermanagement.controller;

import com.infosys.usermanagement.dto.RegisterRequest;
import com.infosys.usermanagement.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockCookie;

import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Base64;

import static com.infosys.usermanagement.util.TestUtil.json;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.BEFORE_EACH_TEST_METHOD)
public class UserControllerTest {

    @Autowired
    MockMvc mvc;
    @Autowired
    UserRepository userRepository;

    String basic = "Basic " + Base64.getEncoder().encodeToString("api-username:api-password".getBytes());

    private final String apiUser = "api-username";
    private final String apiPass = "api-password";

    @BeforeEach
    void clean() {
        // H2 is in-memory; context dirtied between tests – repo should be empty.
        assertThat(userRepository.findAll()).isEmpty();
    }

    @Test
    void register_success_withBasicAuth_returns201_andPersists() throws Exception {
        var req = new RegisterRequest("alice", "password!", "alice@example.com");

        mvc.perform(post("/api/user/register")
                        .header("Authorization", basic)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.message").value("User registered successfully"))
                .andExpect(jsonPath("$.id").isNumber());

        assertThat(userRepository.existsByUsername("alice")).isTrue();
    }

    @Test
    void register_duplicateUsername_returns409() throws Exception {
        // First register
        mvc.perform(post("/api/user/register")
                        .header("Authorization", basic)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(new RegisterRequest("alice","password!","alice@example.com"))))
                .andExpect(status().isCreated());

        // Duplicate
        mvc.perform(post("/api/user/register")
                        .header("Authorization", basic)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(new RegisterRequest("alice","pass123!","alice2@example.com"))))
                .andExpect(status().isConflict());
    }

    @Test
    void register_invalidEmail_returns400() throws Exception {
        mvc.perform(post("/api/user/register")
                        .header("Authorization", basic)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(new RegisterRequest("bob","p@ssw0rd","not-an-email"))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void register_otherValidationErrors_returns422() throws Exception {
        // password too short (min 6)
        mvc.perform(post("/api/user/register")
                        .header("Authorization", basic)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(new RegisterRequest("user111","123","ed@example.com"))))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void register_missingAuth_returns401() throws Exception {
        mvc.perform(post("/api/user/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(new RegisterRequest("noauth","p@ssw0rd","n@e.com"))))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void profile_withSession_returns200_andJson() throws Exception {
        // Arrange: create user via Basic
        mvc.perform(post("/api/user/register")
                        .header("Authorization", basic)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(new RegisterRequest(apiUser,apiPass,"carol@example.com"))))
                .andExpect(status().isCreated());

        // Login to create session (form login)
        var loginResult = mvc.perform(post("/login")
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .param("username", apiUser).param("password", apiPass))
                .andExpect(status().isOk())
                .andReturn();

        var session = (org.springframework.mock.web.MockHttpSession)
                loginResult.getRequest().getSession(false);
        org.assertj.core.api.Assertions.assertThat(session).isNotNull();


        // Profile – session cookie authenticates the call
        mvc.perform(get("/api/user/profile")
                        .session(session)
                        .param("username", apiUser))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value(apiUser))
                .andExpect(jsonPath("$.email").value("carol@example.com"));
    }

    @Test
    void profile_userNotFound_returns404() throws Exception {
        // Login
        var login = mvc.perform(post("/login")
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .param("username", apiUser).param("password", apiPass))
                .andExpect(status().isOk()).andReturn();

        MockHttpSession session = (MockHttpSession) login.getRequest().getSession(false);
        assertThat(session).isNotNull();

        mvc.perform(get("/api/user/profile")
                        .session(session)
                        .param("username", "nobody"))
                .andExpect(status().isNotFound());
    }
}