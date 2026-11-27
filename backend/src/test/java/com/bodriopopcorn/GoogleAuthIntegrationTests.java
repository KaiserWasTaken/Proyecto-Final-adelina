package com.bodriopopcorn;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.bodriopopcorn.service.GoogleIdentityVerifier;
import com.fasterxml.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class GoogleAuthIntegrationTests {
	@Autowired private MockMvc mockMvc;
	@Autowired private ObjectMapper mapper;
	@MockitoBean private GoogleIdentityVerifier verifier;

	@Test
	void googleRegistersAndSubsequentlySignsInWithTheSameAccount() throws Exception {
		String email = UUID.randomUUID() + "@example.test";
		when(verifier.verify("credential")).thenReturn(new GoogleIdentityVerifier.Identity("new-subject", email, "Google User", true));
		String request = "{\"credential\":\"credential\"}";
		String first = mockMvc.perform(post("/api/auth/google").contentType(MediaType.APPLICATION_JSON).content(request))
				.andExpect(status().isOk()).andExpect(jsonPath("$.email").value(email))
				.andExpect(jsonPath("$.role").value("USER")).andReturn().getResponse().getContentAsString();
		String second = mockMvc.perform(post("/api/auth/google").contentType(MediaType.APPLICATION_JSON).content(request))
				.andExpect(status().isOk()).andExpect(jsonPath("$.email").value(email))
				.andReturn().getResponse().getContentAsString();
		org.junit.jupiter.api.Assertions.assertNotEquals(mapper.readTree(first).path("accessToken").asText(),
				mapper.readTree(second).path("accessToken").asText());
	}

	@Test
	void googleLinkRequiresAnExistingAuthenticatedSession() throws Exception {
		String email = UUID.randomUUID() + "@example.test";
		String registered = mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
						.content(mapper.writeValueAsString(java.util.Map.of("email", email, "fullName", "Existing User", "password", "Strong123!"))))
				.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
		String token = mapper.readTree(registered).path("accessToken").asText();
		when(verifier.verify("credential")).thenReturn(new GoogleIdentityVerifier.Identity("linked-subject", email, "User", true));
		String credential = "{\"credential\":\"credential\"}";
		mockMvc.perform(post("/api/auth/google/link").contentType(MediaType.APPLICATION_JSON).content(credential))
				.andExpect(status().isUnauthorized());
		mockMvc.perform(post("/api/auth/google").contentType(MediaType.APPLICATION_JSON).content(credential))
				.andExpect(status().isBadRequest());
		mockMvc.perform(post("/api/auth/google/link").header("Authorization", "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON).content(credential))
				.andExpect(status().isNoContent());
		mockMvc.perform(post("/api/auth/google").contentType(MediaType.APPLICATION_JSON).content(credential))
				.andExpect(status().isOk()).andExpect(jsonPath("$.email").value(email));
	}
}
