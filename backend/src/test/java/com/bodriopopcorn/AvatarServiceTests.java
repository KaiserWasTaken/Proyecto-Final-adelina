package com.bodriopopcorn;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;

import com.bodriopopcorn.service.AvatarService;

class AvatarServiceTests {
	@Test
	void acceptsRealImageAndStoresItForTheAuthenticatedUser() throws Exception {
		var database = org.mockito.Mockito.mock(JdbcTemplate.class);
		var service = new AvatarService(database);
		var output = new ByteArrayOutputStream();
		ImageIO.write(new BufferedImage(2, 2, BufferedImage.TYPE_INT_RGB), "png", output);
		byte[] image = output.toByteArray();

		service.upload("user@example.test", new MockMultipartFile("image", "avatar.png", "image/png", image));

		verify(database).update(anyString(), any(), any(), any());
	}

	@Test
	void rejectsDisguisedImageWithoutWriting() {
		var database = org.mockito.Mockito.mock(JdbcTemplate.class);
		var service = new AvatarService(database);
		var file = new MockMultipartFile("image", "avatar.png", "image/png", "not an image".getBytes());

		assertThrows(IllegalArgumentException.class, () -> service.upload("user@example.test", file));
		verifyNoInteractions(database);
	}

	@Test
	void rejectsOversizedUploadBeforeReadingIt() {
		var database = org.mockito.Mockito.mock(JdbcTemplate.class);
		var service = new AvatarService(database);
		var file = new MockMultipartFile("image", "avatar.png", "image/png", new byte[2 * 1024 * 1024 + 1]);

		assertThrows(IllegalArgumentException.class, () -> service.upload("user@example.test", file));
		verifyNoInteractions(database);
	}
}
