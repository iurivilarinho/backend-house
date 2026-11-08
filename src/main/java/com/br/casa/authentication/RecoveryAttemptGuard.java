package com.br.casa.authentication;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.br.casa.config.TooManyRequestsException;

/**
 * Counts password recovery events (sends and wrong codes) per subject, such as an e-mail or a client address, inside a
 * sliding window. A subject that reaches the limit is refused with 429 until the window passes, even with the right
 * code. Counters live in memory: enough for the single API container; a restart only gives a fresh window of the same
 * few attempts.
 */
@Component
public class RecoveryAttemptGuard {

	private static final int MAX_TRACKED_SUBJECTS = 50_000;

	private final int maxAttempts;
	private final Duration window;
	private final Clock clock;
	private final Map<String, Deque<Instant>> attempts = new ConcurrentHashMap<>();

	@Autowired
	public RecoveryAttemptGuard(@Value("${app.password-recovery.max-attempts:5}") int maxAttempts,
			@Value("${app.password-recovery.lock-minutes:15}") int lockMinutes) {
		this(maxAttempts, Duration.ofMinutes(lockMinutes), Clock.systemUTC());
	}

	RecoveryAttemptGuard(int maxAttempts, Duration window, Clock clock) {
		this.maxAttempts = maxAttempts;
		this.window = window;
		this.clock = clock;
	}

	/** Throws {@link TooManyRequestsException} when any of the subjects is locked. Blank subjects are ignored. */
	public void requireUnlocked(String scope, String message, String... subjects) {
		for (String subject : subjects) {
			if (subject == null || subject.isBlank()) {
				continue;
			}
			long retryAfter = lockedForSeconds(scope, subject);
			if (retryAfter > 0) {
				throw new TooManyRequestsException(message, retryAfter);
			}
		}
	}

	/**
	 * Counts one attempt for each subject.
	 *
	 * @return {@code true} when this attempt locked at least one of the subjects
	 */
	public boolean record(String scope, String... subjects) {
		Instant now = clock.instant();
		if (attempts.size() > MAX_TRACKED_SUBJECTS) {
			evictStale(now);
		}
		boolean locked = false;
		for (String subject : subjects) {
			if (subject == null || subject.isBlank()) {
				continue;
			}
			Deque<Instant> times = attempts.computeIfAbsent(key(scope, subject), ignored -> new ArrayDeque<>());
			synchronized (times) {
				prune(times, now);
				times.addLast(now);
				if (times.size() == maxAttempts) {
					locked = true;
				}
			}
		}
		return locked;
	}

	/** Forgets every counter (tests). */
	void clearAll() {
		attempts.clear();
	}

	private long lockedForSeconds(String scope, String subject) {
		Deque<Instant> times = attempts.get(key(scope, subject));
		if (times == null) {
			return 0;
		}
		Instant now = clock.instant();
		synchronized (times) {
			prune(times, now);
			if (times.size() < maxAttempts) {
				return 0;
			}
			Instant unlockAt = times.peekLast().plus(window);
			return Math.max(1, Duration.between(now, unlockAt).toSeconds());
		}
	}

	private void evictStale(Instant now) {
		attempts.entrySet().removeIf(entry -> {
			Deque<Instant> times = entry.getValue();
			synchronized (times) {
				prune(times, now);
				return times.isEmpty();
			}
		});
	}

	private void prune(Deque<Instant> times, Instant now) {
		Instant oldest = now.minus(window);
		while (!times.isEmpty() && times.peekFirst().isBefore(oldest)) {
			times.removeFirst();
		}
	}

	private static String key(String scope, String subject) {
		return scope + "|" + subject.trim().toLowerCase();
	}
}
