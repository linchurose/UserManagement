package com.infosys.usermanagement;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.infosys.usermanagement.dto.RegisterRequest;
import com.infosys.usermanagement.entity.User;
import com.infosys.usermanagement.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;


@SpringBootTest
class UserManagementApplicationTests {

	@Autowired
	MockMvc mvc;
	@Autowired
	ObjectMapper om;
	@Autowired
	UserRepository repo;
	@Autowired
	PasswordEncoder encoder;

	private static String basic(String u, String p) {
		return "Basic " + java.util.Base64.getEncoder().encodeToString((u + ":" + p).getBytes());
	}

	@BeforeEach
	void seedUser() {
		repo.deleteAll();
		repo.save(User.builder()
				.username("api-username")
				.passwordHash(encoder.encode("api-password"))
				.email("alice@example.com")
				.build());
	}

	@Test
	void register_happyPath() throws Exception {
		var body = new RegisterRequest("user_john","password123","john@ex.com");
		mvc.perform(post("/api/user/register")
						.header("Authorization", basic("api-username","api-password"))
						.contentType(MediaType.APPLICATION_JSON)
						.content(om.writeValueAsString(body)))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.id").exists());
	}

	@Test
	void profile_requiresAuth_and_returnsData() throws Exception {
		mvc.perform(get("/api/user/profile"))
				.andExpect(status().isUnauthorized());

		mvc.perform(get("/api/user/profile")
						.header("Authorization", basic("api-username","api-password")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.username").value("api-username"))
				.andExpect(jsonPath("$.email").value("alice@example.com"));
	}
}