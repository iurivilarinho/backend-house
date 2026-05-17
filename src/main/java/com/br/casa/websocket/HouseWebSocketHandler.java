package com.br.casa.websocket;

import java.io.IOException;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArraySet;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

@Component
public class HouseWebSocketHandler extends TextWebSocketHandler {

	private static final Logger log = LoggerFactory.getLogger(HouseWebSocketHandler.class);

	private final Map<Long, Set<WebSocketSession>> sessionsByHouse = new ConcurrentHashMap<>();

	@Override
	public void afterConnectionEstablished(WebSocketSession session) {
		Long houseId = extractHouseId(session);
		if (houseId == null) {
			closeQuietly(session, CloseStatus.BAD_DATA.withReason("houseId obrigatorio"));
			return;
		}
		sessionsByHouse.computeIfAbsent(houseId, k -> new CopyOnWriteArraySet<>()).add(session);
		log.debug("WS conectado house={} session={}", houseId, session.getId());
	}

	@Override
	public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
		Long houseId = extractHouseId(session);
		if (houseId != null) {
			Set<WebSocketSession> set = sessionsByHouse.get(houseId);
			if (set != null) {
				set.remove(session);
				if (set.isEmpty()) {
					sessionsByHouse.remove(houseId);
				}
			}
		}
		log.debug("WS encerrado session={} status={}", session.getId(), status);
	}

	public void broadcast(Long houseId, String message) {
		Set<WebSocketSession> set = sessionsByHouse.get(houseId);
		if (set == null || set.isEmpty()) {
			return;
		}
		TextMessage msg = new TextMessage(message);
		for (WebSocketSession session : set) {
			if (!session.isOpen()) {
				continue;
			}
			try {
				session.sendMessage(msg);
			} catch (IOException ex) {
				log.warn("Falha enviando WS para session={}: {}", session.getId(), ex.getMessage());
			}
		}
	}

	private Long extractHouseId(WebSocketSession session) {
		Object attr = session.getAttributes().get("houseId");
		if (attr instanceof Long l) {
			return l;
		}
		if (attr instanceof String s) {
			try {
				return Long.parseLong(s);
			} catch (NumberFormatException ignored) {
				return null;
			}
		}
		return null;
	}

	private void closeQuietly(WebSocketSession session, CloseStatus status) {
		try {
			session.close(status);
		} catch (IOException ignored) {
			// ignored
		}
	}
}
