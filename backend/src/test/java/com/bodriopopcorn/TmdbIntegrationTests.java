package com.bodriopopcorn;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;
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
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClientException;

import com.bodriopopcorn.service.TmdbClient;
import com.bodriopopcorn.entity.Genre;
import com.bodriopopcorn.entity.Person;
import com.bodriopopcorn.entity.PersonRoleType;
import com.bodriopopcorn.entity.Title;
import com.bodriopopcorn.entity.TitleCredit;
import com.bodriopopcorn.entity.TitleType;
import com.bodriopopcorn.repository.GenreRepository;
import com.bodriopopcorn.repository.PersonRepository;
import com.bodriopopcorn.repository.TitleRepository;
import com.fasterxml.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class TmdbIntegrationTests {

	@Autowired
	private MockMvc mockMvc;
	@Autowired
	private ObjectMapper objectMapper;
	@Autowired
	private TitleRepository titles;
	@Autowired
	private GenreRepository genres;
	@Autowired
	private PersonRepository people;
	@MockitoBean
	private TmdbClient tmdbClient;

	@Test
	void searchesWithoutCreatingLocalTitlesAndImportsOnlyWhenUsed() throws Exception {
		String token = register();
		when(tmdbClient.search("Star Wars", 1)).thenReturn(objectMapper.readTree("""
				{"page":1,"total_pages":1,"results":[{"id":11,"media_type":"movie","title":"Star Wars"}]}
				"""));
		when(tmdbClient.details("movie", 11)).thenReturn(objectMapper.readTree("""
				{"id":11,"title":"Star Wars","overview":"A story.","release_date":"1977-05-25",
				 "poster_path":"/poster.jpg","runtime":121,"genres":[{"id":878,"name":"Ciencia ficción"}],
				 "credits":{"cast":[],"crew":[{"id":40001,"name":"Test Director","job":"Director"}]}}
				"""));
		mockMvc.perform(get("/api/tmdb/search").header("Authorization", "Bearer " + token)
						.param("query", "Star Wars").param("page", "1"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.results[0].title").value("Star Wars"));
		mockMvc.perform(get("/api/tmdb/movie/11").header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.localTitleId").doesNotExist());
		String saved = mockMvc.perform(post("/api/tmdb/movie/11/watchlist")
						.header("Authorization", "Bearer " + token))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.title.name").value("Star Wars"))
				.andReturn().getResponse().getContentAsString();
		long titleId = objectMapper.readTree(saved).path("title").path("id").asLong();
		mockMvc.perform(get("/api/titles/{id}", titleId).header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.genres[0].name").value("Ciencia ficción"))
				.andExpect(jsonPath("$.credits[0].person.name").value("Test Director"))
				.andExpect(jsonPath("$.credits[0].person.roleType").value("DIRECTOR"));
		String review = mockMvc.perform(post("/api/tmdb/movie/11/reviews")
						.header("Authorization", "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"rating\":4,\"comment\":\"Very good\"}"))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.status").value("PENDING"))
				.andReturn().getResponse().getContentAsString();
		assertEquals(titleId, objectMapper.readTree(review).path("titleId").asLong());
		mockMvc.perform(get("/api/tmdb/movie/11").header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.localTitleId").value(titleId));
	}

	@Test
	@WithMockUser(roles = "ADMIN")
	void refreshesMissingMetadataForExistingTitlesWithoutReplacingLocalGenres() throws Exception {
		Genre localGenre = genres.save(new Genre("Test local genre " + UUID.randomUUID()));
		Title title = new Title(TitleType.MOVIE, "Previously imported", "", 2000);
		title.setTmdbReference("movie", 987654321L);
		title.getGenres().add(localGenre);
		titles.saveAndFlush(title);
		when(tmdbClient.details("movie", 987654321L)).thenReturn(objectMapper.readTree("""
				{"id":987654321,"genres":[{"id":1,"name":"New genre"}],
				 "credits":{"crew":[{"id":40002,"name":"Existing Director","job":"Director"},
				 {"id":40002,"name":"Existing Director","job":"Director"}]}}
				"""));

		mockMvc.perform(post("/api/tmdb/movie/987654321/metadata")).andExpect(status().isNoContent());
		mockMvc.perform(post("/api/tmdb/movie/987654321/metadata")).andExpect(status().isNoContent());
		mockMvc.perform(get("/api/titles/{id}", title.getId()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.genres.length()").value(1))
				.andExpect(jsonPath("$.genres[0].name").value(localGenre.getName()))
				.andExpect(jsonPath("$.credits.length()").value(1))
				.andExpect(jsonPath("$.credits[0].person.name").value("Existing Director"));
	}

	@Test
	@WithMockUser(roles = "USER")
	void regularUsersCannotRefreshMetadata() throws Exception {
		mockMvc.perform(post("/api/tmdb/movie/987654321/metadata")).andExpect(status().isForbidden());
	}

	@Test
	@WithMockUser(roles = "ADMIN")
	void refreshReportsMissingTitlesAndProviderErrors() throws Exception {
		mockMvc.perform(post("/api/tmdb/movie/987654325/metadata")).andExpect(status().isNotFound());
		Title title = new Title(TitleType.MOVIE, "Unavailable", "", 2000);
		title.setTmdbReference("movie", 987654326L);
		titles.saveAndFlush(title);
		when(tmdbClient.details("movie", 987654326L)).thenThrow(new RestClientException("offline"));

		mockMvc.perform(post("/api/tmdb/movie/987654326/metadata"))
				.andExpect(status().isServiceUnavailable());
		mockMvc.perform(get("/api/titles/{id}", title.getId()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.genres.length()").value(0))
				.andExpect(jsonPath("$.credits.length()").value(0));
	}

	@Test
	@WithMockUser(roles = "ADMIN")
	void refreshReusesTmdbDirectorIdentityAndPreservesExistingDirectors() throws Exception {
		Person localDirector = people.save(new Person("Local Director", PersonRoleType.DIRECTOR));
		Title first = new Title(TitleType.MOVIE, "First", "", 2000);
		first.setTmdbReference("movie", 987654322L);
		Title second = new Title(TitleType.MOVIE, "Second", "", 2001);
		second.setTmdbReference("movie", 987654323L);
		Title edited = new Title(TitleType.MOVIE, "Edited", "", 2002);
		edited.setTmdbReference("movie", 987654324L);
		edited.getCredits().add(new TitleCredit(edited, localDirector, null));
		titles.saveAndFlush(first);
		titles.saveAndFlush(second);
		titles.saveAndFlush(edited);
		for (long id : new long[] {987654322L, 987654323L, 987654324L}) {
			when(tmdbClient.details("movie", id)).thenReturn(objectMapper.readTree("""
					{"id":%d,"genres":[],"credits":{"crew":[{"id":40003,"name":"Shared Director","job":"Director"}]}}
					""".formatted(id)));
			mockMvc.perform(post("/api/tmdb/movie/{id}/metadata", id)).andExpect(status().isNoContent());
		}
		String firstResponse = mockMvc.perform(get("/api/titles/{id}", first.getId()))
				.andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
		String secondResponse = mockMvc.perform(get("/api/titles/{id}", second.getId()))
				.andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
		assertEquals(objectMapper.readTree(firstResponse).path("credits").get(0).path("person").path("id").asLong(),
				objectMapper.readTree(secondResponse).path("credits").get(0).path("person").path("id").asLong());
		mockMvc.perform(get("/api/titles/{id}", edited.getId()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.credits.length()").value(1))
				.andExpect(jsonPath("$.credits[0].person.name").value("Local Director"));
	}

	@Test
	void anonymousUsersCannotImportAndInvalidReviewsDoNotCreateTitles() throws Exception {
		mockMvc.perform(post("/api/tmdb/movie/11/watchlist")).andExpect(status().isUnauthorized());
		String token = register();
		mockMvc.perform(post("/api/tmdb/movie/11/reviews").header("Authorization", "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"rating\":8,\"comment\":\"Invalid\"}"))
				.andExpect(status().isBadRequest());
	}

	@Test
	void titleWithoutReleaseDateCannotBeSavedAndRemainsUnlinked() throws Exception {
		String token = register();
		when(tmdbClient.details("tv", 22)).thenReturn(objectMapper.readTree("""
				{"id":22,"name":"Undated Show","first_air_date":"","overview":""}
				"""));
		mockMvc.perform(post("/api/tmdb/tv/22/watchlist").header("Authorization", "Bearer " + token))
				.andExpect(status().isBadRequest());
		mockMvc.perform(get("/api/tmdb/tv/22").header("Authorization", "Bearer " + token))
				.andExpect(status().isOk()).andExpect(jsonPath("$.localTitleId").doesNotExist());
	}

	@Test
	void reportsProviderFailureWithoutReturningAnEmptyCatalog() throws Exception {
		String token = register();
		when(tmdbClient.search("Unavailable", 1)).thenThrow(new RestClientException("offline"));
		mockMvc.perform(get("/api/tmdb/search").header("Authorization", "Bearer " + token)
						.param("query", "Unavailable"))
				.andExpect(status().isServiceUnavailable())
				.andExpect(jsonPath("$.message").value("No se pudo consultar TMDB. Inténtalo más tarde."));
	}

	private String register() throws Exception {
		String response = mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
						.content("{\"email\":\"tmdb-" + UUID.randomUUID()
								+ "@bodriopopcorn.test\",\"password\":\"Demo123!\",\"fullName\":\"TMDB Test\"}"))
				.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
		return objectMapper.readTree(response).path("accessToken").asText();
	}
}
