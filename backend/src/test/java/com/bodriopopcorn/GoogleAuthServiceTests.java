package com.bodriopopcorn;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.bodriopopcorn.repository.RoleRepository;
import com.bodriopopcorn.repository.UserRepository;
import com.bodriopopcorn.entity.Role;
import com.bodriopopcorn.entity.RoleName;
import com.bodriopopcorn.entity.User;
import com.bodriopopcorn.service.AuthService;
import com.bodriopopcorn.service.GoogleAuthService;
import com.bodriopopcorn.service.GoogleIdentityVerifier;

class GoogleAuthServiceTests {
	@Test
	void createsNewGoogleUserWithUserRoleAndAnUnusableRandomPassword() {
		var users = mock(UserRepository.class);
		var roles = mock(RoleRepository.class);
		var auth = mock(AuthService.class);
		var passwords = mock(PasswordEncoder.class);
		var verifier = mock(GoogleIdentityVerifier.class);
		var service = new GoogleAuthService(users, roles, passwords, auth, verifier);
		when(verifier.verify("credential")).thenReturn(new GoogleIdentityVerifier.Identity("subject", "user@example.test", "User", true));
		when(roles.findByName(RoleName.USER)).thenReturn(Optional.of(new Role(RoleName.USER)));
		when(passwords.encode(any())).thenReturn("hash");

		service.login("credential");

		var saved = org.mockito.ArgumentCaptor.forClass(User.class);
		verify(users).save(saved.capture());
		assertEquals("subject", saved.getValue().getGoogleSubject());
		assertEquals(RoleName.USER, saved.getValue().getRole().getName());
		assertNotEquals("credential", saved.getValue().getPasswordHash());
	}

	@Test
	void neverLinksAnExistingAccountByEmailWithoutAuthentication() {
		var users = mock(UserRepository.class);
		var roles = mock(RoleRepository.class);
		var auth = mock(AuthService.class);
		var passwords = mock(PasswordEncoder.class);
		var verifier = mock(GoogleIdentityVerifier.class);
		var service = new GoogleAuthService(users, roles, passwords, auth, verifier);
		when(verifier.verify("credential")).thenReturn(new GoogleIdentityVerifier.Identity("subject", "user@example.test", "User", true));
		when(users.findByGoogleSubject("subject")).thenReturn(Optional.empty());
		when(users.existsByEmail("user@example.test")).thenReturn(true);

		assertThrows(IllegalArgumentException.class, () -> service.login("credential"));
		verifyNoInteractions(auth, roles, passwords);
	}

	@Test
	void linksGoogleOnlyToTheAuthenticatedUser() {
		var users = mock(UserRepository.class);
		var verifier = mock(GoogleIdentityVerifier.class);
		var user = new User("existing@example.test", "hash", "User", new Role(RoleName.USER));
		var service = new GoogleAuthService(users, mock(RoleRepository.class), mock(PasswordEncoder.class),
				mock(AuthService.class), verifier);
		when(verifier.verify("credential")).thenReturn(new GoogleIdentityVerifier.Identity("subject", "different@example.test", "User", false));
		when(users.findByEmail("existing@example.test")).thenReturn(Optional.of(user));

		service.link("existing@example.test", "credential");

		assertEquals("subject", user.getGoogleSubject());
	}

	@Test
	void disabledGoogleUserCannotSignIn() {
		var users = mock(UserRepository.class);
		var verifier = mock(GoogleIdentityVerifier.class);
		var user = new User("existing@example.test", "hash", "User", new Role(RoleName.USER));
		user.setEnabled(false);
		var service = new GoogleAuthService(users, mock(RoleRepository.class), mock(PasswordEncoder.class),
				mock(AuthService.class), verifier);
		when(verifier.verify("credential")).thenReturn(new GoogleIdentityVerifier.Identity("subject", "existing@example.test", "User", true));
		when(users.findByGoogleSubject("subject")).thenReturn(Optional.of(user));

		assertThrows(org.springframework.security.authentication.DisabledException.class, () -> service.login("credential"));
	}

	@Test
	void requires_manual_registration_for_non_authoritative_google_email() {
		var users = mock(UserRepository.class);
		var verifier = mock(GoogleIdentityVerifier.class);
		var service = new GoogleAuthService(users, mock(RoleRepository.class), mock(PasswordEncoder.class),
				mock(AuthService.class), verifier);
		when(verifier.verify("credential")).thenReturn(new GoogleIdentityVerifier.Identity("subject", "user@example.test", "User", false));
		assertThrows(IllegalArgumentException.class, () -> service.login("credential"));
	}
}
