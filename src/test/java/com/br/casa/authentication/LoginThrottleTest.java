package com.br.casa.authentication;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import org.junit.jupiter.api.Test;

class LoginThrottleTest {

	private Instant now = Instant.parse("2026-11-08T12:00:00Z");
	private final LoginThrottle throttle = new LoginThrottle(new Clock() {
		@Override
		public ZoneOffset getZone() {
			return ZoneOffset.UTC;
		}

		@Override
		public Clock withZone(java.time.ZoneId zone) {
			return this;
		}

		@Override
		public Instant instant() {
			return now;
		}
	});

	@Test
	void wrongPasswordsSlowDownOnlyTheAddressTheyCameFromNeverTheOwner() {
		for (int i = 0; i < 5; i++) {
			throttle.check("maria", "203.0.113.5");
			throttle.failed("maria", "203.0.113.5");
		}
		com.br.casa.config.TooManyRequestsException refused = assertThrows(com.br.casa.config.TooManyRequestsException.class, () -> throttle.check("maria", "203.0.113.5"));
		assertTrue(refused.getMessage().contains("30 segundos"), refused.getMessage());
		// the owner, from her own address, is not affected: no lock of the account
		assertDoesNotThrow(() -> throttle.check("maria", "198.51.100.7"));
		now = now.plus(Duration.ofSeconds(31));
		assertDoesNotThrow(() -> throttle.check("maria", "203.0.113.5"));
	}

	@Test
	void theWaitDoublesUpToFifteenMinutesAndTheRightPasswordClearsIt() {
		for (int i = 0; i < 16; i++) {
			throttle.failed("joao", "203.0.113.6");
		}
		com.br.casa.config.TooManyRequestsException refused = assertThrows(com.br.casa.config.TooManyRequestsException.class, () -> throttle.check("joao", "203.0.113.6"));
		assertTrue(refused.getMessage().contains("15 minutos"), refused.getMessage());
		throttle.succeeded("joao", "203.0.113.6");
		assertDoesNotThrow(() -> throttle.check("joao", "203.0.113.6"));
	}

	@Test
	void anAddressSprayingManyLoginsPauses() {
		for (int i = 0; i < 30; i++) {
			throttle.failed("user" + i, "203.0.113.7");
		}
		assertThrows(com.br.casa.config.TooManyRequestsException.class, () -> throttle.check("someone-else", "203.0.113.7"));
		assertDoesNotThrow(() -> throttle.check("someone-else", "198.51.100.8"));
	}
}
