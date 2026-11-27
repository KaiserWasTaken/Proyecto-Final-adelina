package com.bodriopopcorn;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class DomainApiIntegrationTests {

	private static final String DEMO_PASSWORD = "Demo123!";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ObjectMapper objectMapper;

	@Test
	void avatarUploadIsAuthenticatedAndPrivateToTheCurrentUser() throws Exception {
		String first = register();
		String second = register();
		var bytes = new java.io.ByteArrayOutputStream();
		javax.imageio.ImageIO.write(new java.awt.image.BufferedImage(2, 2, java.awt.image.BufferedImage.TYPE_INT_RGB), "png", bytes);
		var image = new org.springframework.mock.web.MockMultipartFile("image", "avatar.png", "image/png", bytes.toByteArray());

		mockMvc.perform(multipart("/api/users/me/avatar").file(image)).andExpect(status().isUnauthorized());
		mockMvc.perform(multipart("/api/users/me/avatar").file(image).header("Authorization", "Bearer " + first))
				.andExpect(status().isNoContent());
		mockMvc.perform(get("/api/users/me/avatar").header("Authorization", "Bearer " + first))
				.andExpect(status().isOk())
				.andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.content().contentType("image/png"));
		mockMvc.perform(get("/api/users/me/avatar").header("Authorization", "Bearer " + second))
				.andExpect(status().isNotFound());
	}

	@Test
	void titleListingIsPaginatedAndSearchable() throws Exception {
		String token = register();
		mockMvc.perform(get("/api/titles")
						.header("Authorization", "Bearer " + token)
						.param("page", "0")
						.param("size", "2")
						.param("sort", "name,asc")
						.param("search", "Lantern"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content.length()").value(1))
				.andExpect(jsonPath("$.content[0].name").value("The Last Lantern"))
				.andExpect(jsonPath("$.size").value(2));
		mockMvc.perform(get("/api/titles")
						.header("Authorization", "Bearer " + token)
						.param("size", "101"))
				.andExpect(status().isBadRequest());
	}

	@Test
	void onlyAdminOrModeratorCanCreateTitlesAndCreditsMapCorrectly() throws Exception {
		String userToken = register();
		mockMvc.perform(post("/api/titles")
						.header("Authorization", "Bearer " + userToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content(titleJson("Unauthorized title", "[1]", "[]")))
				.andExpect(status().isForbidden());

		String adminToken = login("admin@bodriopopcorn.test");
		String person = mockMvc.perform(post("/api/people")
						.header("Authorization", "Bearer " + adminToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"name\":\"Test Performer\",\"roleType\":\"ACTOR\"}"))
				.andExpect(status().isCreated())
				.andReturn()
				.getResponse()
				.getContentAsString();
		long personId = objectMapper.readTree(person).path("id").asLong();

		String response = mockMvc.perform(post("/api/titles")
						.header("Authorization", "Bearer " + adminToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content(titleJson("Test Feature", "[1]",
								"[{\"personId\":" + personId + ",\"characterName\":\"Lead\"}]")))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.credits[0].person.name").value("Test Performer"))
				.andExpect(jsonPath("$.credits[0].characterName").value("Lead"))
				.andReturn()
				.getResponse()
				.getContentAsString();

		assertEquals("Test Feature", objectMapper.readTree(response).path("name").asText());
	}

	@Test
	void genresAreSearchableAndOnlyAdminsCanManageThem() throws Exception {
		String userToken = register();
		mockMvc.perform(get("/api/genres")
						.header("Authorization", "Bearer " + userToken)
						.param("search", "Action")
						.param("page", "0")
						.param("size", "1"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content.length()").value(1))
				.andExpect(jsonPath("$.content[0].name").value("Action"));
		mockMvc.perform(post("/api/genres")
						.header("Authorization", "Bearer " + userToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"name\":\"Unauthorized genre\"}"))
				.andExpect(status().isForbidden());

		String adminToken = login("admin@bodriopopcorn.test");
		String created = mockMvc.perform(post("/api/genres")
						.header("Authorization", "Bearer " + adminToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"name\":\"Temporary genre\"}"))
				.andExpect(status().isCreated())
				.andReturn()
				.getResponse()
				.getContentAsString();
		long genreId = objectMapper.readTree(created).path("id").asLong();
		mockMvc.perform(delete("/api/genres/" + genreId).header("Authorization", "Bearer " + adminToken))
				.andExpect(status().isNoContent());
	}

	@Test
	void reviewModerationUpdatesRatingAndOwnerEditsResetApproval() throws Exception {
		String userToken = register();
		String otherUserToken = register();
		String createdReview = mockMvc.perform(post("/api/reviews")
						.header("Authorization", "Bearer " + userToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"titleId\":15,\"rating\":4,\"comment\":\"A good story.\"}"))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.status").value("PENDING"))
				.andReturn()
				.getResponse()
				.getContentAsString();
		long reviewId = objectMapper.readTree(createdReview).path("id").asLong();

		mockMvc.perform(get("/api/reviews/" + reviewId).header("Authorization", "Bearer " + userToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(reviewId));
		mockMvc.perform(put("/api/reviews/" + reviewId)
						.header("Authorization", "Bearer " + otherUserToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"rating\":2,\"comment\":\"Not my review.\"}"))
				.andExpect(status().isForbidden());
		mockMvc.perform(get("/api/reviews/" + reviewId).header("Authorization", "Bearer " + otherUserToken))
				.andExpect(status().isForbidden());

		String moderatorToken = login("moderator@bodriopopcorn.test");
		mockMvc.perform(patch("/api/reviews/" + reviewId + "/status")
						.header("Authorization", "Bearer " + moderatorToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"status\":\"APPROVED\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("APPROVED"));
		assertRating(15, "4.00", userToken);

		mockMvc.perform(put("/api/reviews/" + reviewId)
						.header("Authorization", "Bearer " + userToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"rating\":2,\"comment\":\"I changed my mind.\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("PENDING"));
		assertRating(15, "0.00", userToken);

		mockMvc.perform(delete("/api/reviews/" + reviewId).header("Authorization", "Bearer " + userToken))
				.andExpect(status().isNoContent());
		assertRating(15, "0.00", userToken);

		String secondReview = mockMvc.perform(post("/api/reviews")
						.header("Authorization", "Bearer " + userToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"titleId\":15,\"rating\":3,\"comment\":\"Approved and then deleted.\"}"))
				.andExpect(status().isCreated())
				.andReturn()
				.getResponse()
				.getContentAsString();
		long secondReviewId = objectMapper.readTree(secondReview).path("id").asLong();
		mockMvc.perform(patch("/api/reviews/" + secondReviewId + "/status")
						.header("Authorization", "Bearer " + moderatorToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"status\":\"APPROVED\"}"))
				.andExpect(status().isOk());
		assertRating(15, "3.00", userToken);
		mockMvc.perform(delete("/api/reviews/" + secondReviewId).header("Authorization", "Bearer " + userToken))
				.andExpect(status().isNoContent());
		assertRating(15, "0.00", userToken);
	}

	@Test
	void reviewRatingIsValidatedBeforePersistence() throws Exception {
		mockMvc.perform(post("/api/reviews")
						.header("Authorization", "Bearer " + register())
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"titleId\":1,\"rating\":6,\"comment\":\"Invalid rating.\"}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.fieldErrors.rating").exists());
	}

	@Test
	void deletingAUserRecalculatesRatingsForTheirApprovedReviews() throws Exception {
		String email = "domain-delete-" + UUID.randomUUID() + "@bodriopopcorn.test";
		String userToken = register(email);
		String createdReview = mockMvc.perform(post("/api/reviews")
						.header("Authorization", "Bearer " + userToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"titleId\":15,\"rating\":5,\"comment\":\"Approved before deletion.\"}"))
				.andExpect(status().isCreated())
				.andReturn()
				.getResponse()
				.getContentAsString();
		long reviewId = objectMapper.readTree(createdReview).path("id").asLong();
		String moderatorToken = login("moderator@bodriopopcorn.test");
		mockMvc.perform(patch("/api/reviews/" + reviewId + "/status")
						.header("Authorization", "Bearer " + moderatorToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"status\":\"APPROVED\"}"))
				.andExpect(status().isOk());
		assertRating(15, "5.00", userToken);

		String adminToken = login("admin@bodriopopcorn.test");
		String users = mockMvc.perform(get("/api/users")
						.header("Authorization", "Bearer " + adminToken)
						.param("search", email)
						.param("page", "0")
						.param("size", "1"))
				.andExpect(status().isOk())
				.andReturn()
				.getResponse()
				.getContentAsString();
		long userId = objectMapper.readTree(users).path("content").get(0).path("id").asLong();
		mockMvc.perform(delete("/api/users/" + userId).header("Authorization", "Bearer " + adminToken))
				.andExpect(status().isNoContent());
		assertRating(15, "0.00", adminToken);
	}

	@Test
	void watchlistIsScopedToCurrentUser() throws Exception {
		String token = register();
		mockMvc.perform(post("/api/watchlist")
						.header("Authorization", "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"titleId\":1}"))
				.andExpect(status().isCreated());

		mockMvc.perform(get("/api/watchlist").header("Authorization", "Bearer " + token)
						.param("page", "0").param("size", "10"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content.length()").value(1))
				.andExpect(jsonPath("$.content[0].title.id").value(1));

		mockMvc.perform(delete("/api/watchlist/1").header("Authorization", "Bearer " + token))
				.andExpect(status().isNoContent());
	}

	@Test
	void profilePhoneMustUseInternationalFormat() throws Exception {
		String token = register();
		for (String phone : new String[] {"+525512345678", "+15551234567", "+123456789012345", "", null}) {
			String value = phone == null ? "null" : "\"" + phone + "\"";
			mockMvc.perform(put("/api/users/me")
							.header("Authorization", "Bearer " + token)
							.contentType(MediaType.APPLICATION_JSON)
							.content("{\"fullName\":\"Domain Test\",\"phone\":" + value + "}"))
					.andExpect(status().isOk());
		}
		for (String phone : new String[] {"9511292384", "+0", "+1", "+1234567890123456", "+52 9511292384", "+52abc"}) {
			mockMvc.perform(put("/api/users/me")
							.header("Authorization", "Bearer " + token)
							.contentType(MediaType.APPLICATION_JSON)
							.content("{\"fullName\":\"Domain Test\",\"phone\":\"" + phone + "\"}"))
					.andExpect(status().isBadRequest())
					.andExpect(jsonPath("$.fieldErrors.phone").exists());
		}
	}

	@Test
	void userAdministrationIsAdminOnlyAndNeverReturnsPasswordHash() throws Exception {
		String userToken = register();
		mockMvc.perform(get("/api/users/me").header("Authorization", "Bearer " + userToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.fullName").value("Domain Test"))
				.andExpect(jsonPath("$.passwordHash").doesNotExist());
		mockMvc.perform(put("/api/users/me")
						.header("Authorization", "Bearer " + userToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"fullName\":\"Updated Domain User\",\"phone\":\"+15555550101\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.fullName").value("Updated Domain User"));
		mockMvc.perform(get("/api/users").header("Authorization", "Bearer " + userToken))
				.andExpect(status().isForbidden());

		String adminToken = login("admin@bodriopopcorn.test");
		mockMvc.perform(get("/api/users")
						.header("Authorization", "Bearer " + adminToken)
						.param("page", "0")
						.param("size", "5")
						.param("sort", "email,asc"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content[0].passwordHash").doesNotExist());
	}

	private String register() throws Exception {
		return register("domain-" + UUID.randomUUID() + "@bodriopopcorn.test");
	}

	private String register(String email) throws Exception {
		String response = mockMvc.perform(post("/api/auth/register")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"email\":\"" + email + "\",\"password\":\"" + DEMO_PASSWORD
								+ "\",\"fullName\":\"Domain Test\"}"))
				.andExpect(status().isCreated())
				.andReturn()
				.getResponse()
				.getContentAsString();
		return objectMapper.readTree(response).path("accessToken").asText();
	}

	private String login(String email) throws Exception {
		String response = mockMvc.perform(post("/api/auth/login")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"email\":\"" + email + "\",\"password\":\"" + DEMO_PASSWORD + "\"}"))
				.andExpect(status().isOk())
				.andReturn()
				.getResponse()
				.getContentAsString();
		JsonNode body = objectMapper.readTree(response);
		return body.path("accessToken").asText();
	}

	private String titleJson(String name, String genreIds, String credits) throws Exception {
		ObjectNode request = objectMapper.createObjectNode();
		request.put("type", "MOVIE");
		request.put("name", name);
		request.put("synopsis", "A feature created for an integration test.");
		request.put("releaseYear", 2025);
		request.put("durationMinutes", 90);
		request.set("genreIds", objectMapper.readTree(genreIds));
		request.set("credits", objectMapper.readTree(credits));
		return objectMapper.writeValueAsString(request);
	}

	private void assertRating(long titleId, String expected, String token) throws Exception {
		String response = mockMvc.perform(get("/api/titles/" + titleId)
						.header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andReturn()
				.getResponse()
				.getContentAsString();
		BigDecimal actual = objectMapper.readTree(response).path("avgRating").decimalValue();
		assertEquals(0, actual.compareTo(new BigDecimal(expected)));
	}

}
