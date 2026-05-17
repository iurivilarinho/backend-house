package com.br.casa.authentication;

import java.io.IOException;
import java.io.PrintWriter;
import java.time.LocalDateTime;

import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import com.br.casa.authentication.token.TokenService;
import com.br.casa.models.User;
import com.br.casa.service.UserService;

import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.models.PathItem.HttpMethod;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
@Schema(description = "Security filter that validates JWT (cookie or Authorization header) and sets the authenticated user in the security context.")
public class SecurityFilter extends OncePerRequestFilter {

	private final TokenService tokenService;
	private final UserService userService;

	public SecurityFilter(TokenService tokenService, UserService userService) {
		this.tokenService = tokenService;
		this.userService = userService;
	}

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
			throws ServletException, IOException {

		HttpMethod method = HttpMethod.valueOf(request.getMethod());

		if (shouldBypassAuthentication(request, method)) {
			filterChain.doFilter(request, response);
			return;
		}

		String jwtToken = extractToken(request);

		if (jwtToken != null && tokenService.isTokenValid(jwtToken)) {
			String subject = tokenService.getSubject(jwtToken);
			User user = userService.findById(Long.parseLong(subject));

			if (user != null) {
				UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(user, null,
						user.getAuthorities());
				SecurityContextHolder.getContext().setAuthentication(authentication);
				filterChain.doFilter(request, response);
				return;
			}

			handleUserNotFound(response);
			return;
		}

		handleInvalidToken(response);
	}

	@Schema(description = "Returns JWT from cookie 'token' or Authorization header (Bearer).")
	private String extractToken(HttpServletRequest request) {
		Cookie[] cookies = request.getCookies();

		if (cookies != null) {
			for (Cookie cookie : cookies) {
				if ("token".equals(cookie.getName())) {
					return cookie.getValue();
				}
			}
		}

		String tokenHeader = request.getHeader("Authorization");
		if (tokenHeader != null && tokenHeader.startsWith("Bearer ")) {
			return tokenHeader.substring(7);
		}

		return null;
	}

	private void handleUserNotFound(HttpServletResponse response) throws IOException {
		response.setStatus(HttpStatus.UNAUTHORIZED.value());
		response.setContentType("application/json;charset=UTF-8");

		try (PrintWriter writer = response.getWriter()) {
			writer.write("{ \"timestamp\": \"" + LocalDateTime.now() + "\", ");
			writer.write("\"message\": [\"Usuario nao encontrado.\"] }");
			writer.flush();
		}
	}

	private boolean shouldBypassAuthentication(HttpServletRequest request, HttpMethod method) {
		String requestUri = request.getRequestURI();

		// Login / refresh / recuperacao de senha
		if (requestUri.startsWith("/auth") && method == HttpMethod.POST) {
			return true;
		}

		// Swagger / OpenAPI
		if (requestUri.startsWith("/swagger") || requestUri.startsWith("/v3")) {
			return true;
		}

		// WebSocket de eventos da casa - validacao acontece no HouseHandshakeInterceptor
		// porque clientes RN nao conseguem enviar Authorization header no handshake.
		if (requestUri.startsWith("/ws/")) {
			return true;
		}

		return false;
	}

	private void handleInvalidToken(HttpServletResponse response) throws IOException {
		response.setStatus(HttpStatus.UNAUTHORIZED.value());
		response.setContentType("application/json;charset=UTF-8");

		try (PrintWriter writer = response.getWriter()) {
			writer.write("{ \"timestamp\": \"" + LocalDateTime.now() + "\", ");
			writer.write("\"message\": [\"Token invalido ou expirado. Faca login novamente.\"] }");
			writer.flush();
		}
	}
}
