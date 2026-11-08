package com.br.casa.authentication;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

import org.junit.jupiter.api.Test;

import com.br.casa.config.TooManyRequestsException;

class RecoveryAttemptGuardTest {

	private static final Instant START = Instant.parse("2026-11-08T12:00:00Z");

	private static final class MutableClock extends Clock {
		private Instant now = START;

		@Override
		public ZoneId getZone() {
			return ZoneOffset.UTC;
		}

		@Override
		public Clock withZone(ZoneId zone) {
			return this;
		}

		@Override
		public Instant instant() {
			return now;
		}

		void advance(Duration duration) {
			now = now.plus(duration);
		}
	}

	@Test
	void shouldLockSubjectAfterMaxAttempts() {
		RecoveryAttemptGuard guard = new RecoveryAttemptGuard(5, Duration.ofMinutes(15), new MutableClock());

		for (int i = 0; i < 4; i++) {
			assertFalse(guard.record("scope", "email:a@b.com"));
		}
		assertDoesNotThrow(() -> guard.requireUnlocked("scope", "locked", "email:a@b.com"));
		assertTrue(guard.record("scope", "email:a@b.com"));

		TooManyRequestsException exception = assertThrows(TooManyRequestsException.class,
				() -> guard.requireUnlocked("scope", "locked", "email:a@b.com"));
		assertTrue(exception.getRetryAfterSeconds() > 0);
	}

	@Test
	void shouldUnlockAfterWindowPasses() {
		MutableClock clock = new MutableClock();
		RecoveryAttemptGuard guard = new RecoveryAttemptGuard(3, Duration.ofMinutes(15), clock);
		for (int i = 0; i < 3; i++) {
			guard.record("scope", "ip:1.2.3.4");
		}
		assertThrows(TooManyRequestsException.class, () -> guard.requireUnlocked("scope", "locked", "ip:1.2.3.4"));

		clock.advance(Duration.ofMinutes(16));

		assertDoesNotThrow(() -> guard.requireUnlocked("scope", "locked", "ip:1.2.3.4"));
	}

	@Test
	void shouldKeepScopesAndSubjectsApartAndIgnoreCase() {
		RecoveryAttemptGuard guard = new RecoveryAttemptGuard(2, Duration.ofMinutes(15), new MutableClock());
		guard.record("send", "email:A@B.com");
		guard.record("send", "email:a@b.com");

		assertThrows(TooManyRequestsException.class, () -> guard.requireUnlocked("send", "locked", "email:a@b.com"));
		assertDoesNotThrow(() -> guard.requireUnlocked("code", "locked", "email:a@b.com"));
		assertDoesNotThrow(() -> guard.requireUnlocked("send", "locked", "email:other@b.com", null, ""));
	}
}
