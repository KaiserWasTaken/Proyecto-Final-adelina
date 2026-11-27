package com.bodriopopcorn;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HexFormat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import com.bodriopopcorn.entity.PasswordResetToken;
import com.bodriopopcorn.repository.PasswordResetTokenRepository;
import com.bodriopopcorn.repository.UserRepository;

@SpringBootTest
@AutoConfigureMockMvc
class PasswordResetIntegrationTests {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private UserRepository userRepository;

	@Autowired
	private PasswordResetTokenRepository tokenRepository;

	@Autowired
	private PasswordEncoder passwordEncoder;

	@Test
	void passwordResetRequestDoesNotRevealWhetherAnEmailExists() throws Exception {
		mockMvc.perform(post("/api/auth/forgot-password")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"email\":\"missing@bodriopopcorn.test\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.message").value(
						"If the account exists, password reset instructions will be sent."));
	}

	@Test
	void passwordResetRejectsAnInvalidToken() throws Exception {
		mockMvc.perform(post("/api/auth/reset-password")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"token\":\"invalid-token\",\"password\":\"Valid123!\"}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Invalid or expired reset token"));
	}

	@Test
	@Transactional
	void validResetTokenCanOnlyBeUsedOnce() throws Exception {
		var user = userRepository.findByEmail("user01@bodriopopcorn.test").orElseThrow();
		String rawToken = "single-use-test-token";
		byte[] tokenDigest = MessageDigest.getInstance("SHA-256")
				.digest(rawToken.getBytes(StandardCharsets.UTF_8));
		tokenRepository.save(new PasswordResetToken(
				user, HexFormat.of().formatHex(tokenDigest), Instant.now().plus(30, ChronoUnit.MINUTES)));

		String request = "{\"token\":\"" + rawToken + "\",\"password\":\"NewPassword123!\"}";
		mockMvc.perform(post("/api/auth/reset-password")
						.contentType(MediaType.APPLICATION_JSON)
						.content(request))
				.andExpect(status().isOk());

		mockMvc.perform(post("/api/auth/reset-password")
						.contentType(MediaType.APPLICATION_JSON)
						.content(request))
				.andExpect(status().isBadRequest());

		var updatedUser = userRepository.findByEmail(user.getEmail()).orElseThrow();
		org.junit.jupiter.api.Assertions.assertTrue(
				passwordEncoder.matches("NewPassword123!", updatedUser.getPasswordHash()));
	}

	@Test
	void passwordResetRequestsAreLimitedPerSourceAddress() throws Exception {
		String request = "{\"email\":\"ip-rate-limit@bodriopopcorn.test\"}";
		for (int attempt = 0; attempt < 5; attempt++) {
			mockMvc.perform(post("/api/auth/forgot-password")
							.with(fromAddress("198.51.100.24"))
							.contentType(MediaType.APPLICATION_JSON)
							.content(request))
					.andExpect(status().isOk());
		}

		mockMvc.perform(post("/api/auth/forgot-password")
						.with(fromAddress("198.51.100.24"))
						.contentType(MediaType.APPLICATION_JSON)
						.content(request))
				.andExpect(status().isTooManyRequests())
				.andExpect(jsonPath("$.status").value(429))
				.andExpect(header().exists("Retry-After"))
				.andExpect(jsonPath("$.message").value(
						"Too many password reset requests. Try again later."));
	}

	@Test
	void passwordResetRequestsAreLimitedPerEmailAcrossDifferentAddresses() throws Exception {
		String request = "{\"email\":\"rate-limit@bodriopopcorn.test\"}";
		for (int attempt = 0; attempt < 5; attempt++) {
			mockMvc.perform(post("/api/auth/forgot-password")
							.with(fromAddress("198.51.100." + (30 + attempt)))
							.contentType(MediaType.APPLICATION_JSON)
							.content(request))
					.andExpect(status().isOk());
		}

		mockMvc.perform(post("/api/auth/forgot-password")
						.with(fromAddress("198.51.100.35"))
						.contentType(MediaType.APPLICATION_JSON)
						.content(request))
				.andExpect(status().isTooManyRequests());
	}

	private RequestPostProcessor fromAddress(String address) {
		return request -> {
			request.setRemoteAddr(address);
			return request;
		};
	}
}
