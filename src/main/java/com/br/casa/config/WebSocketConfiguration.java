package com.br.casa.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

import com.br.casa.authentication.token.TokenService;
import com.br.casa.repository.HouseRepository;
import com.br.casa.websocket.HouseHandshakeInterceptor;
import com.br.casa.websocket.HouseWebSocketHandler;

@Configuration
@EnableWebSocket
public class WebSocketConfiguration implements WebSocketConfigurer {

	private final HouseWebSocketHandler handler;
	private final TokenService tokenService;
	private final HouseRepository houseRepository;
	private final String[] allowedOrigins;

	public WebSocketConfiguration(HouseWebSocketHandler handler, TokenService tokenService,
			HouseRepository houseRepository,
			@Value("${cors.allowed-origins:*}") String allowedOriginsCsv) {
		this.handler = handler;
		this.tokenService = tokenService;
		this.houseRepository = houseRepository;
		this.allowedOrigins = allowedOriginsCsv == null || allowedOriginsCsv.isBlank()
				? new String[] { "*" }
				: allowedOriginsCsv.split("\\s*,\\s*");
	}

	@Override
	public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
		registry.addHandler(handler, "/ws/house")
				.addInterceptors(new HouseHandshakeInterceptor(tokenService, houseRepository))
				.setAllowedOrigins(allowedOrigins);
	}
}
