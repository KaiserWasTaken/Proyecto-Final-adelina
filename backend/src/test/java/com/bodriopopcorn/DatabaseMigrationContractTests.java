package com.bodriopopcorn;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;

class DatabaseMigrationContractTests {

	private static final String SCHEMA_RESOURCE = "/db/migration/V1__create_initial_schema.sql";
	private static final String SEED_RESOURCE = "/db/migration/V2__seed_demo_data.sql";
	private static final String REVOCATION_RESOURCE = "/db/migration/V3__create_revoked_tokens.sql";
	private static final String PEOPLE_RESOURCE = "/db/migration/V4__create_people_and_title_credits.sql";
	private static final String PEOPLE_SEED_RESOURCE = "/db/migration/V5__seed_people_and_title_cast.sql";
	private static final String PASSWORD_RESET_RESOURCE = "/db/migration/V6__create_password_reset_tokens.sql";

	@Test
	void schemaCreatesTheRequiredRelatedTablesAndManyToManyJoin() throws IOException {
		String schema = readResource(SCHEMA_RESOURCE);

		for (String table : new String[] {
				"roles", "users", "titles", "genres", "title_genres", "reviews", "watchlist_items"
		}) {
			assertTrue(schema.contains("CREATE TABLE " + table + " "), "Missing table: " + table);
		}

		assertTrue(schema.contains("FOREIGN KEY (role_id) REFERENCES roles (id)"));
		assertTrue(schema.contains("PRIMARY KEY (title_id, genre_id)"));
		assertTrue(schema.contains("UNIQUE KEY uk_reviews_user_title (user_id, title_id)"));
	}

	@Test
	void seedProvidesFifteenRecordsForEachPrincipalTable() throws IOException {
		String seed = readResource(SEED_RESOURCE);

		for (String table : new String[] { "users", "titles", "genres", "reviews" }) {
			assertEquals(15, countRowsInInsert(seed, table), "Unexpected seed count for " + table);
		}
		assertTrue(seed.contains("AVG(r.rating)") && seed.contains("r.status = 'APPROVED'"),
				"Seeded title ratings must be based on approved reviews");
	}

	@Test
	void seedIncludesAllRolesAndBcryptPasswords() throws IOException {
		String seed = readResource(SEED_RESOURCE);

		for (String role : new String[] { "ADMIN", "MODERATOR", "USER" }) {
			assertTrue(seed.contains("'" + role + "'"), "Missing seeded role: " + role);
		}

		Matcher hashes = Pattern.compile("'\\$2[aby]\\$\\d{2}\\$[./A-Za-z0-9]{53}'").matcher(seed);
		long hashCount = hashes.results().count();
		assertEquals(15, hashCount, "Every demo user must have a BCrypt password hash");
	}

	@Test
	void revocationMigrationStoresTokenIdsAndExpiration() throws IOException {
		String migration = readResource(REVOCATION_RESOURCE);

		assertTrue(migration.contains("CREATE TABLE revoked_tokens"));
		assertTrue(migration.contains("jti VARCHAR(36) NOT NULL"));
		assertTrue(migration.contains("expires_at TIMESTAMP NOT NULL"));
	}

	@Test
	void peopleMigrationCreatesTheCastRelationAndSeedsFifteenPeople() throws IOException {
		String schema = readResource(PEOPLE_RESOURCE);
		String seed = readResource(PEOPLE_SEED_RESOURCE);

		assertTrue(schema.contains("CREATE TABLE people"));
		assertTrue(schema.contains("CREATE TABLE title_credits"));
		assertTrue(seed.contains("RENAME TABLE title_credits TO title_cast"));
		assertEquals(15, countRowsInInsert(seed, "people"));
		assertEquals(15, countRowsInInsert(seed, "title_cast"));
	}

	@Test
	void passwordResetMigrationStoresHashedSingleUseExpiringTokens() throws IOException {
		String migration = readResource(PASSWORD_RESET_RESOURCE);

		assertTrue(migration.contains("CREATE TABLE password_reset_tokens"));
		assertTrue(migration.contains("token_hash CHAR(64) NOT NULL"));
		assertTrue(migration.contains("expires_at TIMESTAMP NOT NULL"));
		assertTrue(migration.contains("used BOOLEAN NOT NULL DEFAULT FALSE"));
		assertTrue(migration.contains("FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE"));
	}

	private String readResource(String path) throws IOException {
		try (InputStream input = getClass().getResourceAsStream(path)) {
			assertNotNull(input, "Missing classpath resource: " + path);
			return new String(input.readAllBytes(), StandardCharsets.UTF_8);
		}
	}

	private long countRowsInInsert(String sql, String table) {
		Matcher insert = Pattern.compile(
				"INSERT INTO " + table + "\\s*\\([^;]+?\\)\\s*VALUES\\s*(.*?);",
				Pattern.CASE_INSENSITIVE | Pattern.DOTALL
		).matcher(sql);
		assertTrue(insert.find(), "Missing seed INSERT for " + table);

		return insert.group(1).lines()
				.map(String::stripLeading)
				.filter(line -> line.startsWith("("))
				.count();
	}
}
