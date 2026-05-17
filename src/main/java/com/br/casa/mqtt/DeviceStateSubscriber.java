package com.br.casa.mqtt;

import java.time.LocalDateTime;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.br.casa.models.ArduinoNode;
import com.br.casa.models.Device;
import com.br.casa.mqtt.MqttTopics.ParsedTopic;
import com.br.casa.repository.ArduinoNodeRepository;
import com.br.casa.repository.DeviceRepository;
import com.br.casa.websocket.HouseEventPublisher;

@Component
public class DeviceStateSubscriber implements MqttMessageHandler {

	private static final Logger log = LoggerFactory.getLogger(DeviceStateSubscriber.class);

	private final DeviceRepository deviceRepository;
	private final ArduinoNodeRepository nodeRepository;
	private final HouseEventPublisher houseEventPublisher;
	private final ApplicationEventPublisher applicationEventPublisher;

	public DeviceStateSubscriber(DeviceRepository deviceRepository, ArduinoNodeRepository nodeRepository,
			HouseEventPublisher houseEventPublisher, ApplicationEventPublisher applicationEventPublisher) {
		this.deviceRepository = deviceRepository;
		this.nodeRepository = nodeRepository;
		this.houseEventPublisher = houseEventPublisher;
		this.applicationEventPublisher = applicationEventPublisher;
	}

	@Override
	@Transactional
	public void onMessage(String topic, String payload) {
		ParsedTopic parsed = MqttTopics.parse(topic);
		if (parsed == null) {
			log.debug("Topico ignorado (formato invalido): {}", topic);
			return;
		}
		switch (parsed.kind()) {
			case "state" -> handleState(parsed, payload);
			case "status" -> handleStatus(parsed, payload);
			default -> log.debug("Topico de tipo desconhecido: {}", topic);
		}
	}

	private void handleState(ParsedTopic parsed, String payload) {
		if (parsed.deviceId() == null) {
			return;
		}
		Optional<Device> opt = deviceRepository.findById(parsed.deviceId());
		if (opt.isEmpty()) {
			log.warn("State recebido para dispositivo inexistente id={}", parsed.deviceId());
			return;
		}
		Device device = opt.get();
		device.setState(payload);
		deviceRepository.save(device);
		houseEventPublisher.publishDeviceState(parsed.houseId(), device.getId(), payload);
	}

	private void handleStatus(ParsedTopic parsed, String payload) {
		Optional<ArduinoNode> opt = nodeRepository.findById(parsed.nodeId());
		if (opt.isEmpty()) {
			log.warn("Status recebido para node inexistente id={}", parsed.nodeId());
			return;
		}
		ArduinoNode node = opt.get();
		boolean wasOffline = !node.isOnline();
		boolean online = "online".equalsIgnoreCase(payload != null ? payload.trim() : "");
		node.setOnline(online);
		if (online) {
			node.setLastConnectedAt(LocalDateTime.now());
		}
		nodeRepository.save(node);
		houseEventPublisher.publishNodeStatus(parsed.houseId(), node.getId(), online);

		if (online && wasOffline) {
			applicationEventPublisher.publishEvent(new NodeProvisioningRequestedEvent(node.getId()));
		}
	}
}
