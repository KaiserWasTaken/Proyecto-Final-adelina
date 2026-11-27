package com.bodriopopcorn.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.net.InetSocketAddress;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPublicKey;
import java.time.Instant;
import java.util.Date;

import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.BadCredentialsException;

import com.nimbusds.jose.jwk.RSAKey;
import com.sun.net.httpserver.HttpServer;

import io.jsonwebtoken.Jwts;

class GoogleIdentityVerifierTests {
	@Test
	void verifiesSignatureAudienceIssuerExpiryAndVerifiedEmail() throws Exception {
		var generator = KeyPairGenerator.getInstance("RSA");
		generator.initialize(2048);
		KeyPair key = generator.generateKeyPair();
		var jwk = new RSAKey.Builder((RSAPublicKey) key.getPublic()).keyID("test").build();
		var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
		server.createContext("/keys", exchange -> {
			byte[] body = ("{\"keys\":[" + jwk.toJSONString() + "]}").getBytes(java.nio.charset.StandardCharsets.UTF_8);
			exchange.getResponseHeaders().set("Content-Type", "application/json");
			exchange.sendResponseHeaders(200, body.length);
			try (var output = exchange.getResponseBody()) { output.write(body); }
		});
		server.start();
		try {
			var verifier = new GoogleIdentityVerifier("client-id", "http://127.0.0.1:" + server.getAddress().getPort() + "/keys");
			String valid = token(key, "client-id", "https://accounts.google.com", true, Instant.now().plusSeconds(300));
			assertEquals("google-subject", verifier.verify(valid).subject());
			org.junit.jupiter.api.Assertions.assertFalse(verifier.verify(valid).authoritativeEmail());
			org.junit.jupiter.api.Assertions.assertTrue(verifier.verify(token(key, "user@gmail.com", null)).authoritativeEmail());
			org.junit.jupiter.api.Assertions.assertTrue(verifier.verify(token(key, "user@workspace.test", "workspace.test")).authoritativeEmail());
			assertThrows(BadCredentialsException.class, () -> verifier.verify(token(key, "other-client", "https://accounts.google.com", true, Instant.now().plusSeconds(300))));
			assertThrows(BadCredentialsException.class, () -> verifier.verify(token(key, "client-id", "https://invalid.test", true, Instant.now().plusSeconds(300))));
			assertThrows(BadCredentialsException.class, () -> verifier.verify(token(key, "client-id", "https://accounts.google.com", true, Instant.now().minusSeconds(300))));
			assertThrows(BadCredentialsException.class, () -> verifier.verify(token(key, "client-id", "https://accounts.google.com", false, Instant.now().plusSeconds(300))));
			KeyPair other = generator.generateKeyPair();
			assertThrows(BadCredentialsException.class, () -> verifier.verify(token(other, "client-id", "https://accounts.google.com", true, Instant.now().plusSeconds(300))));
		} finally {
			server.stop(0);
		}
	}

	private String token(KeyPair key, String audience, String issuer, boolean verified, Instant expires) {
		return Jwts.builder().header().keyId("test").and()
				.subject("google-subject").issuer(issuer).audience().add(audience).and()
				.expiration(Date.from(expires)).claim("email", "user@example.test")
				.claim("email_verified", verified).claim("name", "User")
				.signWith(key.getPrivate()).compact();
	}

	private String token(KeyPair key, String email, String hostedDomain) {
		var builder = Jwts.builder().header().keyId("test").and()
				.subject("google-subject").issuer("https://accounts.google.com").audience().add("client-id").and()
				.expiration(Date.from(Instant.now().plusSeconds(300))).claim("email", email)
				.claim("email_verified", true).claim("name", "User");
		if (hostedDomain != null) builder.claim("hd", hostedDomain);
		return builder.signWith(key.getPrivate()).compact();
	}
}
