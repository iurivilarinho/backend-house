package com.br.casa.websocket;

import org.springframework.stereotype.Component;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

@Component
public class HouseEventPublisher {

	private final HouseWebSocketHandler handler;
	private final ObjectMapper objectMapper;

	public HouseEventPublisher(HouseWebSocketHandler handler, ObjectMapper objectMapper) {
		this.handler = handler;
		this.objectMapper = objectMapper;
	}

	public void publishDeviceState(Long houseId, Long deviceId, String stateJson) {
		ObjectNode envelope = objectMapper.createObjectNode();
		envelope.put("type", "DEVICE_STATE");
		envelope.put("houseId", houseId);
		envelope.put("deviceId", deviceId);
		envelope.set("state", parseOrText(stateJson));
		send(houseId, envelope);
	}

	public void publishNodeStatus(Long houseId, Long nodeId, boolean online) {
		ObjectNode envelope = objectMapper.createObjectNode();
		envelope.put("type", "NODE_STATUS");
		envelope.put("houseId", houseId);
		envelope.put("nodeId", nodeId);
		envelope.put("online", online);
		send(houseId, envelope);
	}

	private JsonNode parseOrText(String raw) {
		if (raw == null) {
			return objectMapper.nullNode();
		}
		try {
			return objectMapper.readTree(raw);
		} catch (JsonProcessingException ex) {
			return objectMapper.getNodeFactory().textNode(raw);
		}
	}

	private void send(Long houseId, ObjectNode envelope) {
		try {
			handler.broadcast(houseId, objectMapper.writeValueAsString(envelope));
		} catch (JsonProcessingException ex) {
			// WS broadcast nao deve impactar fluxo de negocio
		}
	}
}
