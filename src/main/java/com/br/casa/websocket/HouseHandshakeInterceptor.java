package com.br.casa.websocket;

import java.util.Map;

import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.http.server.ServletServerHttpRequest;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.HandshakeInterceptor;

import com.br.casa.authentication.token.TokenService;
import com.br.casa.models.House;
import com.br.casa.models.User;
import com.br.casa.repository.HouseRepository;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;

public class HouseHandshakeInterceptor implements HandshakeInterceptor {

	private final TokenService tokenService;
	private final HouseRepository houseRepository;

	public HouseHandshakeInterceptor(TokenService tokenService, HouseRepository houseRepository) {
		this.tokenService = tokenService;
		this.houseRepository = houseRepository;
	}

	@Override
	public boolean beforeHandshake(ServerHttpRequest request, ServerHttpResponse response, WebSocketHandler wsHandler,
			Map<String, Object> attributes) {
		if (!(request instanceof ServletServerHttpRequest servletRequest)) {
			return false;
		}
		HttpServletRequest req = servletRequest.getServletRequest();

		Long houseId = parseHouseId(req.getParameter("houseId"));
		if (houseId == null) {
			return false;
		}

		String token = extractToken(req);
		if (token == null || !tokenService.isTokenValid(token)) {
			return false;
		}

		User user = tokenService.getUserFromToken(token);
		if (user == null) {
			return false;
		}

		House house = houseRepository.findByIdAndUserId(houseId, user.getId()).orElse(null);
		if (house == null) {
			return false;
		}

		attributes.put("houseId", houseId);
		attributes.put("userId", user.getId());
		return true;
	}

	@Override
	public void afterHandshake(ServerHttpRequest request, ServerHttpResponse response, WebSocketHandler wsHandler,
			Exception exception) {
		// no-op
	}

	private Long parseHouseId(String raw) {
		if (raw == null || raw.isBlank()) {
			return null;
		}
		try {
			return Long.parseLong(raw);
		} catch (NumberFormatException ex) {
			return null;
		}
	}

	private String extractToken(HttpServletRequest req) {
		String header = req.getHeader("Authorization");
		if (header != null && header.startsWith("Bearer ")) {
			return header.substring(7);
		}

		String queryToken = req.getParameter("token");
		if (queryToken != null && !queryToken.isBlank()) {
			return queryToken;
		}

		Cookie[] cookies = req.getCookies();
		if (cookies != null) {
			for (Cookie cookie : cookies) {
				if ("token".equals(cookie.getName())) {
					return cookie.getValue();
				}
			}
		}

		return null;
	}
}
