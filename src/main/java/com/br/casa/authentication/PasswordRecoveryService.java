package com.br.casa.authentication;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.Executor;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.br.casa.authentication.models.RecoveryPassword;
import com.br.casa.authentication.repository.RecoveryPasswordRepository;
import com.br.casa.authentication.request.RecoveryPasswordRequest;
import com.br.casa.authentication.token.RefreshTokenService;
import com.br.casa.models.User;
import com.br.casa.service.AuditLogService;
import com.br.casa.service.UserService;
import com.br.casa.util.EmailSenderService;

/**
 * Password recovery by e-mailed link. Each link carries a 128-bit random code that lives one hour; only its SHA-256 is
 * stored and the comparison is constant time. Sends and wrong codes are counted per e-mail and per client address:
 * reaching the limit locks them (429) for the window, and a link that collects too many wrong codes is erased. The
 * answer to a send never tells whether the e-mail has an account, a reset revokes every session of the user, every
 * step goes to the audit log and the owner of the account is warned by e-mail.
 */
@Service
public class PasswordRecoveryService {

	private static final Logger LOG = LoggerFactory.getLogger(PasswordRecoveryService.class);

	static final int EXPIRATION_MINUTES = 60;
	static final int MAX_WRONG_CODES_PER_LINK = 5;
	private static final int CODE_BYTES = 16;
	private static final SecureRandom SECURE_RANDOM = new SecureRandom();
	static final String SEND_SCOPE = "recovery-send";
	static final String CODE_SCOPE = "recovery-code";
	static final String INVALID = "Código de recuperação inválido ou expirado. Peça um novo link.";
	static final String LOCKED = "Muitas tentativas de recuperação de senha. Aguarde alguns minutos e tente de novo.";

	private final EmailSenderService emailService;
	private final UserService userService;
	private final RecoveryPasswordRepository recoveryRepository;
	private final AuditLogService auditLogService;
	private final RefreshTokenService refreshTokenService;
	private final RecoveryAttemptGuard attemptGuard;
	private final String linkBaseUrl;
	private final Executor mailExecutor;

	@Autowired
	public PasswordRecoveryService(EmailSenderService emailService, UserService userService,
			RecoveryPasswordRepository recoveryRepository, AuditLogService auditLogService,
			RefreshTokenService refreshTokenService, RecoveryAttemptGuard attemptGuard,
			@Value("${app.password-recovery.link-base-url:}") String linkBaseUrl,
			@Value("${cors.allowed-origins:}") String allowedOrigins) {
		this(emailService, userService, recoveryRepository, auditLogService, refreshTokenService, attemptGuard,
				resolveLinkBase(linkBaseUrl, allowedOrigins), defaultMailExecutor());
	}

	PasswordRecoveryService(EmailSenderService emailService, UserService userService,
			RecoveryPasswordRepository recoveryRepository, AuditLogService auditLogService,
			RefreshTokenService refreshTokenService, RecoveryAttemptGuard attemptGuard, String linkBaseUrl,
			Executor mailExecutor) {
		this.emailService = emailService;
		this.userService = userService;
		this.recoveryRepository = recoveryRepository;
		this.auditLogService = auditLogService;
		this.refreshTokenService = refreshTokenService;
		this.attemptGuard = attemptGuard;
		this.linkBaseUrl = linkBaseUrl;
		this.mailExecutor = mailExecutor;
	}

	/**
	 * E-mails a recovery link to the user of {@code email}. Answers the same way whether or not the e-mail exists (the
	 * message goes out in the background, so the response time does not tell either). Refused with 429 after too many
	 * requests for the same e-mail or client address.
	 *
	 * @return validity of the link in seconds
	 */
	@Transactional
	public int sendRecoveryEmail(String email, String clientAddress) {
		String normalized = normalize(email);
		attemptGuard.requireUnlocked(SEND_SCOPE, LOCKED, emailSubject(normalized), ipSubject(clientAddress));
		attemptGuard.record(SEND_SCOPE, emailSubject(normalized), ipSubject(clientAddress));

		Optional<User> found = normalized.isEmpty() ? Optional.empty() : userService.findOptionalByEmail(normalized);
		if (found.isEmpty()) {
			audit("PASSWORD_RECOVERY_SENT", null, normalized, clientAddress,
					"Unknown e-mail; nothing sent.");
			return EXPIRATION_MINUTES * 60;
		}
		User user = found.get();

		// One live link at a time.
		recoveryRepository.deleteByUserId(user.getId());
		String code = generateCode();
		recoveryRepository
				.save(new RecoveryPassword(hash(code), LocalDateTime.now().plusMinutes(EXPIRATION_MINUTES), user));
		audit("PASSWORD_RECOVERY_SENT", user.getId(), normalized, clientAddress,
				"Recovery link sent.");

		String to = user.getEmail();
		String html = buildRecoveryEmailHtml(code, buildLink(to, code), firstName(user));
		sendQuietly(to, "Recuperação de senha - Casa Smart", html);
		return EXPIRATION_MINUTES * 60;
	}

	/** Checks a code without using it: 403 when wrong or expired, 429 when locked. */
	@Transactional(noRollbackFor = AccessDeniedException.class)
	public void validateCode(String code, String email, String clientAddress) {
		match(code, email, clientAddress);
	}

	/**
	 * Sets the new password with a valid code, erases every pending link of the user, revokes all sessions, records the
	 * reset and warns the owner of the account by e-mail.
	 */
	@Transactional(noRollbackFor = AccessDeniedException.class)
	public void resetPassword(RecoveryPasswordRequest form, String clientAddress) {
		User user = match(form.getCode(), form.getEmail(), clientAddress);

		userService.resetPassword(user, form.getNewPassword());
		recoveryRepository.deleteByUserId(user.getId());
		refreshTokenService.revokeAllForUser(user);
		audit("PASSWORD_RESET", user.getId(), user.getEmail(), clientAddress,
				"Password reset with a recovery link; all sessions revoked.");

		sendQuietly(user.getEmail(), "Sua senha foi alterada - Casa Smart", buildPasswordChangedEmailHtml(firstName(user)));
	}

	/** The user whose live link carries {@code code}; counts and locks wrong codes. */
	private User match(String code, String email, String clientAddress) {
		String normalized = normalize(email);
		String typed = code == null ? "" : code.trim();
		attemptGuard.requireUnlocked(CODE_SCOPE, LOCKED, emailSubject(normalized), ipSubject(clientAddress));

		Optional<User> found = normalized.isEmpty() ? Optional.empty() : userService.findOptionalByEmail(normalized);
		List<RecoveryPassword> live = found
				.map(user -> recoveryRepository.findByUserIdAndExpirationDateAfter(user.getId(), LocalDateTime.now()))
				.orElse(List.of());

		byte[] typedHash = hash(typed).getBytes(StandardCharsets.US_ASCII);
		boolean ok = false;
		for (RecoveryPassword recovery : live) {
			ok |= MessageDigest.isEqual(typedHash, recovery.getCodeHash().getBytes(StandardCharsets.US_ASCII));
		}
		if (ok && !typed.isEmpty()) {
			return found.get();
		}
		failed(found.orElse(null), live, normalized, clientAddress);
		throw new AccessDeniedException(INVALID);
	}

	private void failed(User user, List<RecoveryPassword> live, String email, String clientAddress) {
		boolean locked = attemptGuard.record(CODE_SCOPE, emailSubject(email), ipSubject(clientAddress));
		boolean erased = false;
		for (RecoveryPassword recovery : live) {
			recovery.setFailedAttempts(recovery.getFailedAttempts() + 1);
			erased |= recovery.getFailedAttempts() >= MAX_WRONG_CODES_PER_LINK;
		}
		if (erased) {
			recoveryRepository.deleteByUserId(user.getId());
		} else if (!live.isEmpty()) {
			recoveryRepository.saveAll(live);
		}
		Long userId = user != null ? user.getId() : null;
		audit("PASSWORD_RECOVERY_FAILED", userId, email, clientAddress,
				"Wrong or expired recovery code.");
		if (locked || erased) {
			audit("PASSWORD_RECOVERY_LOCKED", userId, email, clientAddress,
					erased ? "Too many wrong codes; the pending links were erased." : "Too many wrong codes; locked.");
		}
	}

	private void audit(String action, Long userId, String email, String clientAddress, String details) {
		String from = clientAddress == null || clientAddress.isBlank() ? "unknown address" : clientAddress;
		auditLogService.register("User", userId != null ? userId : 0L, action, "recovery:" + email,
				details + " E-mail '" + email + "' from " + from + ".");
	}

	private void sendQuietly(String to, String subject, String html) {
		if (to == null || to.isBlank()) {
			return;
		}
		try {
			mailExecutor.execute(() -> {
				try {
					emailService.send(to, subject, html, true);
				} catch (RuntimeException exception) {
					LOG.warn("Recovery e-mail failed: {}", exception.getMessage());
				}
			});
		} catch (RuntimeException rejected) {
			LOG.warn("Recovery e-mail dropped: {}", rejected.getMessage());
		}
	}

	String buildLink(String email, String code) {
		return linkBaseUrl + "/recuperar-senha?email=" + URLEncoder.encode(email, StandardCharsets.UTF_8) + "&code="
				+ code;
	}

	/**
	 * Address of the web panel used in the link: the configured one, else the first allowed CORS origin. Never the Host
	 * or Origin of the anonymous request, which an attacker could point at his own site to collect the code.
	 */
	static String resolveLinkBase(String configured, String allowedOrigins) {
		String base = configured == null ? "" : configured.trim();
		if (base.isEmpty() && allowedOrigins != null) {
			base = allowedOrigins.split(",")[0].trim();
		}
		while (base.endsWith("/")) {
			base = base.substring(0, base.length() - 1);
		}
		return base;
	}

	private static Executor defaultMailExecutor() {
		return new ThreadPoolExecutor(1, 1, 0, TimeUnit.MILLISECONDS, new LinkedBlockingQueue<>(200), runnable -> {
			Thread thread = new Thread(runnable, "recovery-mail");
			thread.setDaemon(true);
			return thread;
		}, new ThreadPoolExecutor.AbortPolicy());
	}

	private static String normalize(String email) {
		return email == null ? "" : email.trim();
	}

	private static String emailSubject(String email) {
		return email.isEmpty() ? null : "email:" + email;
	}

	private static String ipSubject(String clientAddress) {
		return clientAddress == null || clientAddress.isBlank() ? null : "ip:" + clientAddress;
	}

	private static String firstName(User user) {
		String name = user.getName();
		return name == null || name.isBlank() ? "" : name.trim().split(" ")[0];
	}

	/** 128 random bits, URL safe (22 characters). */
	static String generateCode() {
		byte[] bytes = new byte[CODE_BYTES];
		SECURE_RANDOM.nextBytes(bytes);
		return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
	}

	static String hash(String code) {
		try {
			MessageDigest digest = MessageDigest.getInstance("SHA-256");
			return HexFormat.of().formatHex(digest.digest(code.getBytes(StandardCharsets.UTF_8)));
		} catch (NoSuchAlgorithmException exception) {
			throw new IllegalStateException("SHA-256 is not available.", exception);
		}
	}

	private String buildRecoveryEmailHtml(String code, String link, String firstName) {
		return "<!DOCTYPE html>"
				+ "<html><head><meta charset=\"UTF-8\"></head>"
				+ "<body style=\"margin:0;padding:0;background-color:#ffffff;font-family:'Segoe UI',Roboto,Arial,sans-serif;\">"
				+ "<table role=\"presentation\" width=\"100%\" cellpadding=\"0\" cellspacing=\"0\" style=\"padding:40px 0;\">"
				+ "<tr><td align=\"center\">"

				// Card
				+ "<table role=\"presentation\" width=\"480\" cellpadding=\"0\" cellspacing=\"0\" style=\"background-color:#ffffff;border-radius:12px;border:1px solid #e4e4e7;overflow:hidden;\">"

				// Header
				+ "<tr><td style=\"padding:32px 32px 0 32px;\">"
				+ "<p style=\"margin:0 0 8px 0;font-size:10px;font-weight:600;letter-spacing:1.5px;text-transform:uppercase;color:#6b7e71;\">Recuperação de senha</p>"
				+ "<h1 style=\"margin:0 0 12px 0;font-size:22px;font-weight:700;color:#18181b;\">Olá, " + escapeHtml(firstName) + "</h1>"
				+ "<p style=\"margin:0;font-size:14px;line-height:1.6;color:#52525b;\">"
				+ "Clique no botão abaixo para escolher uma nova senha. O link <span style=\"color:#1d4ed8;font-weight:600;\">vale " + EXPIRATION_MINUTES + " minutos</span> e só pode ser usado uma vez."
				+ "</p>"
				+ "</td></tr>"

				// Button
				+ "<tr><td align=\"center\" style=\"padding:28px 32px 12px 32px;\">"
				+ "<a href=\"" + escapeHtml(link) + "\" style=\"display:inline-block;background-color:#1d4ed8;color:#ffffff;text-decoration:none;font-size:15px;font-weight:600;padding:12px 28px;border-radius:8px;\">Redefinir senha</a>"
				+ "</td></tr>"

				// Code for typing
				+ "<tr><td align=\"center\" style=\"padding:8px 32px 28px 32px;\">"
				+ "<p style=\"margin:0 0 6px 0;font-size:12px;color:#71717a;\">Ou copie o código na tela de recuperação:</p>"
				+ "<p style=\"margin:0;font-size:16px;font-weight:700;letter-spacing:1px;color:#18181b;font-family:Consolas,'Courier New',monospace;word-break:break-all;\">"
				+ escapeHtml(code)
				+ "</p>"
				+ "</td></tr>"

				// Warning
				+ "<tr><td style=\"background-color:#f6f6f6;padding:20px 32px;\">"
				+ "<p style=\"margin:0 0 4px 0;font-size:13px;color:#71717a;line-height:1.5;\">"
				+ "Se não foi você que solicitou, ignore este e-mail: sua senha continua a mesma."
				+ "</p>"
				+ "<p style=\"margin:0;font-size:13px;color:#71717a;line-height:1.5;\">"
				+ "Para sua segurança, nunca compartilhe este link com outras pessoas."
				+ "</p>"
				+ "</td></tr>"

				+ "</table>"

				// Footer
				+ "<p style=\"margin:20px 0 0 0;font-size:12px;color:#a1a1aa;text-align:center;\">"
				+ "E-mail automático &middot; não é necessário responder"
				+ "</p>"

				+ "</td></tr></table>"
				+ "</body></html>";
	}

	private String buildPasswordChangedEmailHtml(String firstName) {
		return "<!DOCTYPE html>"
				+ "<html><head><meta charset=\"UTF-8\"></head>"
				+ "<body style=\"margin:0;padding:0;background-color:#ffffff;font-family:'Segoe UI',Roboto,Arial,sans-serif;\">"
				+ "<table role=\"presentation\" width=\"100%\" cellpadding=\"0\" cellspacing=\"0\" style=\"padding:40px 0;\">"
				+ "<tr><td align=\"center\">"
				+ "<table role=\"presentation\" width=\"480\" cellpadding=\"0\" cellspacing=\"0\" style=\"background-color:#ffffff;border-radius:12px;border:1px solid #e4e4e7;overflow:hidden;\">"
				+ "<tr><td style=\"padding:32px;\">"
				+ "<h1 style=\"margin:0 0 12px 0;font-size:22px;font-weight:700;color:#18181b;\">Olá, " + escapeHtml(firstName) + "</h1>"
				+ "<p style=\"margin:0 0 8px 0;font-size:14px;line-height:1.6;color:#52525b;\">"
				+ "A senha da sua conta foi alterada agora pelo link de recuperação, e as sessões abertas foram encerradas."
				+ "</p>"
				+ "<p style=\"margin:0;font-size:14px;line-height:1.6;color:#52525b;\">"
				+ "Se não foi você, avise o administrador do sistema e peça um novo link de recuperação."
				+ "</p>"
				+ "</td></tr></table>"
				+ "</td></tr></table>"
				+ "</body></html>";
	}

	private String escapeHtml(String value) {
		if (value == null) {
			return "";
		}
		return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")
				.replace("'", "&#39;");
	}
}
