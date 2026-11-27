package com.bodriopopcorn;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import com.bodriopopcorn.entity.ReviewStatus;
import com.bodriopopcorn.service.EmailService;
import com.bodriopopcorn.service.MetaWhatsAppClient;
import com.bodriopopcorn.service.SmsService;
import com.bodriopopcorn.service.TwilioMessagingClient;
import com.bodriopopcorn.service.WhatsAppService;
import com.twilio.http.TwilioRestClient;
import com.twilio.rest.api.v2010.account.Message;
import com.twilio.rest.api.v2010.account.MessageCreator;
import com.twilio.type.PhoneNumber;

class NotificationServiceTests {

	@Test
	void welcomeEmailUsesConfiguredSenderAndRecipient() {
		JavaMailSender mailSender = mock(JavaMailSender.class);
		EmailService emailService = new EmailService(providerFor(mailSender), "noreply@example.test");

		emailService.sendWelcomeEmail("person@example.test", "Test User");

		var message = org.mockito.ArgumentCaptor.forClass(SimpleMailMessage.class);
		verify(mailSender).send(message.capture());
		assertEquals("noreply@example.test", message.getValue().getFrom());
		assertEquals("person@example.test", message.getValue().getTo()[0]);
		assertEquals("Bienvenido a BodrioPopcorn", message.getValue().getSubject());
	}

	@Test
	void emailDeliveryFailureDoesNotEscapeTheService() {
		JavaMailSender mailSender = mock(JavaMailSender.class);
		doThrow(new MailSendException("SMTP unavailable"))
				.when(mailSender).send(any(SimpleMailMessage.class));
		EmailService emailService = new EmailService(providerFor(mailSender), "noreply@example.test");

		assertDoesNotThrow(() -> emailService.sendWelcomeEmail("person@example.test", "Test User"));
	}

	@Test
	void missingEmailConfigurationSkipsDelivery() {
		JavaMailSender mailSender = mock(JavaMailSender.class);
		EmailService emailService = new EmailService(providerFor(mailSender), "");

		emailService.sendWelcomeEmail("person@example.test", "Test User");

		org.mockito.Mockito.verifyNoInteractions(mailSender);
	}

	@SuppressWarnings("unchecked")
	private ObjectProvider<JavaMailSender> providerFor(JavaMailSender mailSender) {
		ObjectProvider<JavaMailSender> mailSenders = mock(ObjectProvider.class);
		when(mailSenders.getIfAvailable()).thenReturn(mailSender);
		return mailSenders;
	}

	@Test
	void smsAndWhatsAppUseExpectedRecipientsAndMessages() {
		TwilioMessagingClient twilioClient = mock(TwilioMessagingClient.class);
		MetaWhatsAppClient metaClient = mock(MetaWhatsAppClient.class);
		SmsService smsService = new SmsService(twilioClient, false);
		WhatsAppService whatsAppService = new WhatsAppService(metaClient);

		smsService.sendPasswordChangedNotice("+15551234567");
		whatsAppService.sendReviewStatus("+15551234567", "A Film", ReviewStatus.APPROVED);
		whatsAppService.sendReviewStatus("+15551234567", "Another Film", ReviewStatus.REJECTED);

		verify(twilioClient).sendSms("+15551234567",
				"La contraseña de tu cuenta de BodrioPopcorn fue restablecida.");
		verify(metaClient).sendWhatsApp("+15551234567", "Tu reseña de \"A Film\" fue aprobada.");
		verify(metaClient).sendWhatsApp("+15551234567", "Tu reseña de \"Another Film\" fue rechazada.");
	}

	@Test
	void trialSmsUsesTwilioTemplateInsteadOfCustomSecurityNotice() {
		TwilioMessagingClient twilioClient = mock(TwilioMessagingClient.class);
		SmsService smsService = new SmsService(twilioClient, true);

		smsService.sendPasswordChangedNotice("+15551234567");

		verify(twilioClient).sendSms("+15551234567", "sms_2fa");
	}

	@Test
	void trialSmsUsesTheSenderAssignedToEachRecipient() {
		var client = new TwilioMessagingClient("account", "token", "+15550000000", true,
				"+15550000001:+15550000011,+15550000002:+15550000012");
		var creator = mock(MessageCreator.class);
		try (var messages = mockStatic(Message.class)) {
			messages.when(() -> Message.creator(any(PhoneNumber.class), any(PhoneNumber.class), anyString()))
					.thenReturn(creator);

			client.sendSms("+15550000001", "sms_2fa");
			client.sendSms("+15550000002", "sms_2fa");

			messages.verify(() -> Message.creator(
					argThat((PhoneNumber phone) -> phone.getEndpoint().equals("+15550000001")),
					argThat((PhoneNumber phone) -> phone.getEndpoint().equals("+15550000011")), anyString()));
			messages.verify(() -> Message.creator(
					argThat((PhoneNumber phone) -> phone.getEndpoint().equals("+15550000002")),
					argThat((PhoneNumber phone) -> phone.getEndpoint().equals("+15550000012")), anyString()));
			verify(creator, times(2)).create(any(TwilioRestClient.class));
		}
	}

	@Test
	void trialSmsRejectsUnmappedRecipientsAndInvalidMappings() {
		var client = new TwilioMessagingClient("account", "token", "+15550000000", true,
				"+15550000001:+15550000011");
		assertThrows(IllegalStateException.class, () -> client.sendSms("+15550000002", "sms_2fa"));
		assertThrows(IllegalArgumentException.class,
				() -> new TwilioMessagingClient("account", "token", "+15550000000", true,
						"+15550000001:+15550000011,+15550000001:+15550000012"));
		assertThrows(IllegalArgumentException.class,
				() -> new TwilioMessagingClient("account", "token", "+15550000000", true, "invalid"));
	}

	@Test
	void paidSmsAndUnconfiguredTrialKeepTheExistingSender() {
		var creator = mock(MessageCreator.class);
		try (var messages = mockStatic(Message.class)) {
			messages.when(() -> Message.creator(any(PhoneNumber.class), any(PhoneNumber.class), anyString()))
					.thenReturn(creator);
			new TwilioMessagingClient("account", "token", "+15550000000", false,
					"+15550000001:+15550000011").sendSms("+15550000001", "notice");
			new TwilioMessagingClient("account", "token", "+15550000000", true, "")
					.sendSms("+15550000001", "sms_2fa");

			messages.verify(() -> Message.creator(any(PhoneNumber.class),
					argThat((PhoneNumber phone) -> phone.getEndpoint().equals("+15550000000")), anyString()), times(2));
		}
	}

	@Test
	void messagingDeliveryFailureDoesNotEscapeTheServices() {
		TwilioMessagingClient twilioClient = mock(TwilioMessagingClient.class);
		MetaWhatsAppClient metaClient = mock(MetaWhatsAppClient.class);
		doThrow(new IllegalStateException("Twilio is not configured"))
				.when(twilioClient).sendSms(any(String.class), any(String.class));
		doThrow(new IllegalStateException("Meta is not configured"))
				.when(metaClient).sendWhatsApp(any(String.class), any(String.class));

		assertDoesNotThrow(() -> new SmsService(twilioClient, false).sendPasswordChangedNotice("+15551234567"));
		assertDoesNotThrow(() -> new WhatsAppService(metaClient)
				.sendReviewStatus("+15551234567", "A Film", ReviewStatus.APPROVED));
	}

	@Test
	void whatsAppSkipsMissingPhoneAndContainsNetworkErrors() {
		MetaWhatsAppClient metaClient = mock(MetaWhatsAppClient.class);
		WhatsAppService service = new WhatsAppService(metaClient);
		service.sendReviewStatus(null, "A Film", ReviewStatus.APPROVED);
		org.mockito.Mockito.verifyNoInteractions(metaClient);

		doThrow(new RestClientException("Provider unavailable"))
				.when(metaClient).sendWhatsApp(any(String.class), any(String.class));
		assertDoesNotThrow(() -> service.sendReviewStatus("+15551234567", "A Film", ReviewStatus.APPROVED));
	}

	@Test
	void metaWhatsAppSendsAuthenticatedTextMessage() {
		RestClient.Builder builder = RestClient.builder();
		MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
		server.expect(requestTo("https://graph.facebook.com/v23.0/123456/messages"))
				.andExpect(method(HttpMethod.POST))
				.andExpect(header("Authorization", "Bearer test-token"))
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
				.andExpect(content().json("""
						{"messaging_product":"whatsapp","recipient_type":"individual",
						 "to":"+15551234567","type":"text","text":{"body":"Test message"}}
						"""))
				.andRespond(withSuccess());

		new MetaWhatsAppClient(builder.build(), "123456", "test-token")
				.sendWhatsApp("+15551234567", "Test message");

		server.verify();
	}

	@Test
	void metaWhatsAppRejectsMissingConfigurationAndSurfacesApiErrors() {
		RestClient.Builder builder = RestClient.builder();
		MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
		assertThrows(IllegalStateException.class,
				() -> new MetaWhatsAppClient(builder.build(), "", "").sendWhatsApp("+15551234567", "Test"));
		assertThrows(IllegalArgumentException.class,
				() -> new MetaWhatsAppClient(builder.build(), "not-an-id", "test-token")
						.sendWhatsApp("+15551234567", "Test"));
		server.expect(requestTo("https://graph.facebook.com/v23.0/123456/messages"))
				.andRespond(withStatus(HttpStatus.BAD_REQUEST));

		assertThrows(RestClientResponseException.class,
				() -> new MetaWhatsAppClient(builder.build(), "123456", "test-token")
						.sendWhatsApp("+15551234567", "Test"));
		server.verify();
	}
}
