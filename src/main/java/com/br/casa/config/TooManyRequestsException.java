package com.br.casa.config;

/** Request refused because the caller hit a rate limit or a lockout; answered with 429 and {@code Retry-After}. */
public class TooManyRequestsException extends RuntimeException {

	private static final long serialVersionUID = 1L;

	private final long retryAfterSeconds;

	public TooManyRequestsException(String message, long retryAfterSeconds) {
		super(message);
		this.retryAfterSeconds = retryAfterSeconds;
	}

	public long getRetryAfterSeconds() {
		return retryAfterSeconds;
	}
}
