package com.br.casa.authentication;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.br.casa.config.TooManyRequestsException;

/**
 * Brute force on the login without locking anybody out (security review of 08/11/2026). Wrong passwords of one login
 * from one address get a growing wait: 5 free tries, then 30 seconds doubling up to 15 minutes. An address with many
 * wrong passwords over any logins pauses for 15 minutes. Nothing locks the account itself: whoever knows a login can
 * only slow down his own address, never keep the owner out. The right password clears the wait of its address.
 * Counters live in memory: a restart clears them.
 */
@Component
public class LoginThrottle {

	static final int FREE_TRIES = 5;
	static final Duration FIRST_WAIT = Duration.ofSeconds(30);
	static final Duration MAX_WAIT = Duration.ofMinutes(15);
	static final int ADDRESS_FAILURES = 30;
	static final Duration WINDOW = Duration.ofMinutes(15);
	private static final int MAX_KEYS = 50_000;

	private final Map<String, Deque<Instant>> failures = new ConcurrentHashMap<>();
	private final Map<String, Instant> waitUntil = new ConcurrentHashMap<>();
	private final Clock clock;

	@Autowired
	public LoginThrottle() {
		this(Clock.systemUTC());
	}

	LoginThrottle(Clock clock) {
		this.clock = clock;
	}

	/** Refuses (429) while this login waits on this address, or while the address is paused. */
	public void check(String login, String ip) {
		Instant now = clock.instant();
		refuseWhileWaiting(pair(login, ip), now);
		refuseWhileWaiting(address(ip), now);
	}

	/** A wrong password: the wait of the login on this address grows; the address counts too. */
	public void failed(String login, String ip) {
		Instant now = clock.instant();
		String pair = pair(login, ip);
		int count = count(pair, now);
		if (count >= FREE_TRIES) {
			long factor = 1L << Math.min(count - FREE_TRIES, 10);
			Duration wait = FIRST_WAIT.multipliedBy(factor);
			waitUntil.put(pair, now.plus(wait.compareTo(MAX_WAIT) > 0 ? MAX_WAIT : wait));
		}
		String address = address(ip);
		if (count(address, now) >= ADDRESS_FAILURES) {
			waitUntil.put(address, now.plus(WINDOW));
			failures.remove(address);
		}
	}

	/** The right password clears the wait of the login on this address. */
	public void succeeded(String login, String ip) {
		String pair = pair(login, ip);
		failures.remove(pair);
		waitUntil.remove(pair);
	}

	private int count(String key, Instant now) {
		if (failures.size() > MAX_KEYS) {
			failures.clear();
			waitUntil.values().removeIf(until -> !now.isBefore(until));
		}
		Deque<Instant> recent = failures.computeIfAbsent(key, k -> new ArrayDeque<>());
		synchronized (recent) {
			Instant since = now.minus(WINDOW.plus(MAX_WAIT));
			while (!recent.isEmpty() && !recent.peekFirst().isAfter(since)) {
				recent.pollFirst();
			}
			recent.addLast(now);
			return recent.size();
		}
	}

	private void refuseWhileWaiting(String key, Instant now) {
		Instant until = waitUntil.get(key);
		if (until == null) {
			return;
		}
		if (!now.isBefore(until)) {
			waitUntil.remove(key);
			return;
		}
		long seconds = Math.max(1, Duration.between(now, until).toSeconds());
		String when = seconds < 60 ? seconds + " segundos"
				: ((seconds + 59) / 60) + (((seconds + 59) / 60) == 1 ? " minuto" : " minutos");
		throw new TooManyRequestsException(
				"Muitas tentativas de entrar. Tente de novo em " + when + " ou use \"Esqueci minha senha\".", seconds);
	}

	private static String pair(String login, String ip) {
		return "pair:" + tenant() + ":" + normalize(login) + "|" + normalize(ip);
	}

	private static String address(String ip) {
		return "ip:" + tenant() + ":" + normalize(ip);
	}

	private static String tenant() {
		return "-";
	}

	private static String normalize(String value) {
		return value == null ? "-" : value.trim().toLowerCase(Locale.ROOT);
	}
}
