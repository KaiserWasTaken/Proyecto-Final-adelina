package com.bodriopopcorn;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import com.bodriopopcorn.service.TmdbClient;

class TmdbClientTests {

	@Test
	void searchesInSpanishWithBearerAuthenticationAndEscapedQuery() {
		RestClient.Builder builder = RestClient.builder();
		MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
		server.expect(requestTo("https://api.themoviedb.org/3/search/multi?query=Star%20Wars%20%26%20friends&language=es-MX&include_adult=false&page=2"))
				.andExpect(method(HttpMethod.GET))
				.andExpect(header("Authorization", "Bearer test-token"))
				.andRespond(withSuccess("""
						{"page":2,"total_pages":3,"results":[{"id":11,"media_type":"movie","title":"Star Wars"}]}
						""", MediaType.APPLICATION_JSON));

		var result = new TmdbClient(builder.build(), "test-token").search("Star Wars & friends", 2);

		assertEquals(2, result.path("page").asInt());
		assertEquals("Star Wars", result.path("results").get(0).path("title").asText());
		server.verify();
	}

	@Test
	void loadsMovieOrSeriesDetailsWithCredits() {
		RestClient.Builder builder = RestClient.builder();
		MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
		server.expect(requestTo("https://api.themoviedb.org/3/tv/42?language=es-MX&append_to_response=credits"))
				.andExpect(header("Authorization", "Bearer test-token"))
				.andRespond(withSuccess("{\"id\":42,\"name\":\"Example\"}", MediaType.APPLICATION_JSON));

		assertEquals("Example", new TmdbClient(builder.build(), "test-token")
				.details("tv", 42).path("name").asText());
		server.verify();
	}

	@Test
	void rejectsMissingConfigurationAndInvalidArgumentsAndSurfacesProviderErrors() {
		RestClient.Builder builder = RestClient.builder();
		MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
		TmdbClient client = new TmdbClient(builder.build(), "test-token");
		assertThrows(IllegalStateException.class, () -> new TmdbClient(builder.build(), "").search("Test", 1));
		assertThrows(IllegalArgumentException.class, () -> client.search(" ", 1));
		assertThrows(IllegalArgumentException.class, () -> client.search("Test", 0));
		assertThrows(IllegalArgumentException.class, () -> client.details("person", 1));
		assertThrows(IllegalArgumentException.class, () -> client.details("movie", 0));
		server.expect(requestTo("https://api.themoviedb.org/3/movie/1?language=es-MX&append_to_response=credits"))
				.andRespond(withStatus(HttpStatus.SERVICE_UNAVAILABLE));
		assertThrows(RestClientResponseException.class, () -> client.details("movie", 1));
		server.verify();
	}

	@Test
	void rejectsMalformedProviderResponsesInsteadOfShowingEmptyResults() {
		RestClient.Builder builder = RestClient.builder();
		MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
		server.expect(requestTo("https://api.themoviedb.org/3/search/multi?query=Test&language=es-MX&include_adult=false&page=1"))
				.andRespond(withSuccess("{\"page\":1}", MediaType.APPLICATION_JSON));
		assertThrows(IllegalStateException.class, () -> new TmdbClient(builder.build(), "test-token").search("Test", 1));
		server.verify();
	}
}
