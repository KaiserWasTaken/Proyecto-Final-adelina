package com.bodriopopcorn;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.bodriopopcorn.entity.RoleName;
import com.bodriopopcorn.repository.RevokedTokenRepository;
import com.bodriopopcorn.repository.UserRepository;
import com.bodriopopcorn.security.JwtService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AuthIntegrationTests {

	private static final String PASSWORD = "Demo123!";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ObjectMapper objectMapper;

	@Autowired
	private UserRepository userRepository;

	@Autowired
	private RevokedTokenRepository revokedTokenRepository;

	@Autowired
	private JwtService jwtService;

	@Autowired
	private PasswordEncoder passwordEncoder;

	@Test
	void registrationCreatesUserWithHashedPasswordAndIssuesUserToken() throws Exception {
		String email = newEmail();

		String response = mockMvc.perform(post("/api/auth/register")
						.contentType(MediaType.APPLICATION_JSON)
						.content(registrationJson(email, PASSWORD)))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.tokenType").value("Bearer"))
				.andExpect(jsonPath("$.role").value(RoleName.USER.name()))
				.andReturn()
				.getResponse()
				.getContentAsString();

		assertTrue(objectMapper.readTree(response).path("accessToken").asText().length() > 20);
		var user = userRepository.findByEmail(email).orElseThrow();
		assertNotEquals(PASSWORD, user.getPasswordHash());
		assertTrue(passwordEncoder.matches(PASSWORD, user.getPasswordHash()));
		assertEquals(RoleName.USER, user.getRole().getName());
	}

	@Test
	void registrationRejectsWeakPasswordsWithFieldErrors() throws Exception {
		mockMvc.perform(post("/api/auth/register")
						.contentType(MediaType.APPLICATION_JSON)
						.content(registrationJson(newEmail(), "weak")))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.fieldErrors.password").exists());
	}

	@Test
	void malformedJsonReturnsBadRequest() throws Exception {
		mockMvc.perform(post("/api/auth/register")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.fieldErrors").isEmpty());
	}

	@Test
	void duplicateEmailReturnsFieldError() throws Exception {
		String email = newEmail();
		register(email, PASSWORD);

		mockMvc.perform(post("/api/auth/register")
						.contentType(MediaType.APPLICATION_JSON)
						.content(registrationJson(email, PASSWORD)))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.fieldErrors.email").exists());
	}

	@Test
	void loginTokenAuthenticatesTheCurrentUser() throws Exception {
		String email = newEmail();
		register(email, PASSWORD);

		String token = login(email, PASSWORD);

		mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.email").value(email))
				.andExpect(jsonPath("$.role").value(RoleName.USER.name()));
	}

	@Test
	@Transactional(propagation = Propagation.NOT_SUPPORTED)
	void loginWorksWithoutAnOuterTestTransaction() throws Exception {
		String email = newEmail();
		try {
			register(email, PASSWORD);
			String token = login(email, PASSWORD);
			mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
					.andExpect(status().isOk())
					.andExpect(jsonPath("$.email").value(email));
		} finally {
			userRepository.findByEmail(email).ifPresent(userRepository::delete);
		}
	}

	@Test
	void invalidCredentialsAreUnauthorized() throws Exception {
		String email = newEmail();
		register(email, PASSWORD);

		mockMvc.perform(post("/api/auth/login")
						.contentType(MediaType.APPLICATION_JSON)
						.content(loginJson(email, "Wrong123!")))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.status").value(401))
				.andExpect(jsonPath("$.path").value("/api/auth/login"));
	}

	@Test
	void malformedBearerTokenIsUnauthorized() throws Exception {
		mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer invalid.token.value"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.status").value(401));
	}

	@Test
	@Transactional(propagation = Propagation.NOT_SUPPORTED)
	void logoutRevokesTokenAndRejectsFurtherRequests() throws Exception {
		String email = newEmail();
		String token = null;
		try {
			token = register(email, PASSWORD);

			mockMvc.perform(post("/api/auth/logout").header("Authorization", "Bearer " + token))
					.andExpect(status().isNoContent());

			mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
					.andExpect(status().isUnauthorized());
		} finally {
			if (token != null) {
				revokedTokenRepository.deleteById(jwtService.parseClaims(token).getId());
			}
			userRepository.findByEmail(email).ifPresent(userRepository::delete);
		}
	}

	@Test
	void anonymousAndRegularUsersCannotAccessAdminRoutes() throws Exception {
		mockMvc.perform(get("/api/admin/probe"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.status").value(401));

		String token = register(newEmail(), PASSWORD);
		mockMvc.perform(get("/api/admin/probe").header("Authorization", "Bearer " + token))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.status").value(403));
	}

	@Test
	void moderatorAndAdminRolesPassTheirRouteRules() throws Exception {
		String moderatorToken = login("moderator@bodriopopcorn.test", PASSWORD);
		mockMvc.perform(get("/api/moderator/probe").header("Authorization", "Bearer " + moderatorToken))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.status").value(404));

		String adminToken = login("admin@bodriopopcorn.test", PASSWORD);
		mockMvc.perform(get("/api/admin/probe").header("Authorization", "Bearer " + adminToken))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.status").value(404));
	}

	private String register(String email, String password) throws Exception {
		String response = mockMvc.perform(post("/api/auth/register")
						.contentType(MediaType.APPLICATION_JSON)
						.content(registrationJson(email, password)))
				.andExpect(status().isCreated())
				.andReturn()
				.getResponse()
				.getContentAsString();
		JsonNode body = objectMapper.readTree(response);
		return body.path("accessToken").asText();
	}

	private String login(String email, String password) throws Exception {
		String response = mockMvc.perform(post("/api/auth/login")
						.contentType(MediaType.APPLICATION_JSON)
						.content(loginJson(email, password)))
				.andExpect(status().isOk())
				.andReturn()
				.getResponse()
				.getContentAsString();
		return objectMapper.readTree(response).path("accessToken").asText();
	}

	private String registrationJson(String email, String password) throws Exception {
		return objectMapper.writeValueAsString(new RegistrationInput(email, password, "Test User"));
	}

	private String loginJson(String email, String password) throws Exception {
		return objectMapper.writeValueAsString(new LoginInput(email, password));
	}

	private String newEmail() {
		return "test-" + UUID.randomUUID() + "@bodriopopcorn.test";
	}

	private record RegistrationInput(String email, String password, String fullName) {
	}

	private record LoginInput(String email, String password) {
	}
}
