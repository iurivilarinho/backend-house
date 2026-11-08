package com.br.casa.authentication;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.util.ReflectionTestUtils;

import com.br.casa.authentication.models.RecoveryPassword;
import com.br.casa.authentication.repository.RecoveryPasswordRepository;
import com.br.casa.service.AuditLogService;
import com.br.casa.authentication.request.RecoveryPasswordRequest;
import com.br.casa.authentication.token.RefreshTokenService;
import com.br.casa.config.TooManyRequestsException;
import com.br.casa.models.User;
import com.br.casa.service.UserService;
import com.br.casa.util.EmailSenderService;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PasswordRecoveryServiceTest {

	private static final String EMAIL = "maria@empresa.com";
	private static final String IP = "203.0.113.7";
	private static final Pattern CODE_IN_LINK = Pattern.compile("code=([A-Za-z0-9_-]+)");

	@Mock
	private EmailSenderService emailService;

	@Mock
	private UserService userService;

	@Mock
	private RecoveryPasswordRepository recoveryRepository;

	@Mock
	private AuditLogService auditLogService;

	@Mock
	private RefreshTokenService refreshTokenService;

	private RecoveryAttemptGuard guard;
	private PasswordRecoveryService service;
	private User user;
	private final List<RecoveryPassword> stored = new ArrayList<>();

	@BeforeEach
	void setUp() {
		guard = new RecoveryAttemptGuard(5, Duration.ofMinutes(15), java.time.Clock.systemUTC());
		service = new PasswordRecoveryService(emailService, userService, recoveryRepository, auditLogService,
				refreshTokenService, guard, "https://painel.example", Runnable::run);
		user = new User();
		ReflectionTestUtils.setField(user, "id", 7L);
		user.setName("Maria Souza");
		user.setEmail(EMAIL);
		when(userService.findOptionalByEmail(EMAIL)).thenReturn(Optional.of(user));
		when(userService.findOptionalByEmail("ninguem@empresa.com")).thenReturn(Optional.empty());
		when(recoveryRepository.save(any(RecoveryPassword.class))).thenAnswer(invocation -> {
			RecoveryPassword recovery = invocation.getArgument(0);
			stored.add(recovery);
			return recovery;
		});
		when(recoveryRepository.findByUserIdAndExpirationDateAfter(eq(7L), any(LocalDateTime.class)))
				.thenAnswer(invocation -> {
					LocalDateTime now = invocation.getArgument(1);
					return stored.stream().filter(r -> r.getExpirationDate().isAfter(now)).toList();
				});
		org.mockito.Mockito.doAnswer(invocation -> {
			stored.clear();
			return null;
		}).when(recoveryRepository).deleteByUserId(7L);
	}

	private String sendAndCaptureCode() {
		int expires = service.sendRecoveryEmail(EMAIL, IP);
		assertEquals(3600, expires);
		ArgumentCaptor<String> html = ArgumentCaptor.forClass(String.class);
		verify(emailService).send(eq(EMAIL), anyString(), html.capture(), eq(true));
		Matcher matcher = CODE_IN_LINK.matcher(html.getValue());
		assertTrue(matcher.find(), "the e-mail must carry the link with the code");
		return matcher.group(1);
	}

	@Test
	void shouldSendLinkWithLongRandomCodeAndStoreOnlyItsHash() {
		String code = sendAndCaptureCode();

		assertEquals(22, code.length());
		assertEquals(1, stored.size());
		assertNotEquals(code, stored.get(0).getCodeHash());
		assertEquals(PasswordRecoveryService.hash(code), stored.get(0).getCodeHash());
		LocalDateTime expiry = stored.get(0).getExpirationDate();
		assertTrue(expiry.isAfter(LocalDateTime.now().plusMinutes(59)));
		assertTrue(expiry.isBefore(LocalDateTime.now().plusMinutes(61)));
	}

	@Test
	void shouldBuildLinkOnConfiguredPanelAddress() {
		String link = service.buildLink(EMAIL, "abc");
		assertEquals("https://painel.example/recuperar-senha?email=maria%40empresa.com&code=abc", link);
		assertEquals("https://casa.example",
				PasswordRecoveryService.resolveLinkBase("", "https://casa.example/,http://localhost:5173"));
		assertEquals("https://x.example", PasswordRecoveryService.resolveLinkBase("https://x.example/", "http://a"));
	}

	@Test
	void shouldAnswerTheSameForUnknownEmail() {
		int expires = service.sendRecoveryEmail("ninguem@empresa.com", IP);

		assertEquals(3600, expires);
		verify(emailService, never()).send(anyString(), anyString(), anyString(), any());
		verify(recoveryRepository, never()).save(any());
	}

	@Test
	void shouldRefuseSendsAfterLimitPerEmail() {
		for (int i = 0; i < 5; i++) {
			service.sendRecoveryEmail("ninguem@empresa.com", "10.0.0." + i);
		}
		assertThrows(TooManyRequestsException.class, () -> service.sendRecoveryEmail("ninguem@empresa.com", "10.9.9.9"));
	}

	@Test
	void shouldRefuseSendsAfterLimitPerAddress() {
		for (int i = 0; i < 5; i++) {
			service.sendRecoveryEmail("user" + i + "@empresa.com", IP);
		}
		assertThrows(TooManyRequestsException.class, () -> service.sendRecoveryEmail(EMAIL, IP));
	}

	@Test
	void shouldValidateAndResetWithRightCodeAndRevokeSessions() {
		String code = sendAndCaptureCode();
		assertDoesNotThrow(() -> service.validateCode(code, EMAIL, IP));

		RecoveryPasswordRequest form = new RecoveryPasswordRequest();
		form.setEmail(EMAIL);
		form.setCode(code);
		form.setNewPassword("xicara-roxa-92");
		service.resetPassword(form, IP);

		verify(userService).resetPassword(user, "xicara-roxa-92");
		verify(refreshTokenService).revokeAllForUser(user);
		assertTrue(stored.isEmpty(), "the link is single use");
		verify(emailService).send(eq(EMAIL), eq("Sua senha foi alterada - Casa Smart"), anyString(), eq(true));
		verify(auditLogService).register(eq("User"), eq(7L), eq("PASSWORD_RESET"), anyString(), anyString());

		assertThrows(AccessDeniedException.class, () -> service.resetPassword(form, IP));
	}

	@Test
	void shouldRejectFourDigitCode() {
		sendAndCaptureCode();
		assertThrows(AccessDeniedException.class, () -> service.validateCode("1234", EMAIL, IP));
	}

	@Test
	void shouldRejectExpiredCode() {
		String code = sendAndCaptureCode();
		stored.get(0).setExpirationDate(LocalDateTime.now().minusSeconds(1));

		assertThrows(AccessDeniedException.class, () -> service.validateCode(code, EMAIL, IP));
	}

	@Test
	void wrongCodesFromOneAddressPauseItButNeverLockTheOwnerOut() {
		String code = sendAndCaptureCode();
		for (int i = 0; i < 5; i++) {
			String wrong = "wrong-" + i;
			assertThrows(AccessDeniedException.class, () -> service.validateCode(wrong, EMAIL, "203.0.113.9"));
		}
		// the attacker's address pauses, even with the right code
		assertThrows(TooManyRequestsException.class, () -> service.validateCode(code, EMAIL, "203.0.113.9"));
		verify(auditLogService, org.mockito.Mockito.atLeastOnce()).register(eq("User"), eq(7L),
				eq("PASSWORD_RECOVERY_LOCKED"), anyString(), anyString());
		// the owner, from his address, still uses the link he received
		assertFalse(stored.isEmpty(), "wrong codes of somebody else never erase the link");
		service.validateCode(code, EMAIL, "192.0.2.1");
	}

	@Test
	void shouldLockAddressThatGuessesAcrossEmails() {
		for (int i = 0; i < 5; i++) {
			String other = "x" + i + "@empresa.com";
			assertThrows(AccessDeniedException.class, () -> service.validateCode("abcd", other, IP));
		}
		assertThrows(TooManyRequestsException.class, () -> service.validateCode("abcd", EMAIL, IP));
	}

	@Test
	void shouldAnswerSameErrorForUnknownEmailOnValidate() {
		AccessDeniedException unknown = assertThrows(AccessDeniedException.class,
				() -> service.validateCode("abcd", "ninguem@empresa.com", IP));
		sendAndCaptureCode();
		AccessDeniedException known = assertThrows(AccessDeniedException.class,
				() -> service.validateCode("abcd", EMAIL, "192.0.2.50"));
		assertEquals(unknown.getMessage(), known.getMessage());
	}

	@Test
	void shouldGenerateDistinctCodes() {
		assertFalse(PasswordRecoveryService.generateCode().equals(PasswordRecoveryService.generateCode()));
	}
}
