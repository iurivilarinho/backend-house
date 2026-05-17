package com.br.casa.mqtt;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import com.br.casa.models.ArduinoNode;
import com.br.casa.models.Device;
import com.br.casa.repository.ArduinoNodeRepository;
import com.br.casa.repository.DeviceRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

@Service
public class DeviceProvisioningService {

	private static final Logger log = LoggerFactory.getLogger(DeviceProvisioningService.class);

	private final DeviceRepository deviceRepository;
	private final ArduinoNodeRepository nodeRepository;
	private final DeviceCommandPublisher commandPublisher;
	private final ObjectMapper objectMapper;

	public DeviceProvisioningService(DeviceRepository deviceRepository, ArduinoNodeRepository nodeRepository,
			DeviceCommandPublisher commandPublisher, ObjectMapper objectMapper) {
		this.deviceRepository = deviceRepository;
		this.nodeRepository = nodeRepository;
		this.commandPublisher = commandPublisher;
		this.objectMapper = objectMapper;
	}

	@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
	@Transactional(propagation = Propagation.REQUIRES_NEW, readOnly = true)
	public void onProvisioningRequested(NodeProvisioningRequestedEvent event) {
		nodeRepository.findById(event.nodeId()).ifPresentOrElse(this::provisionNode,
				() -> log.warn("Provisionamento ignorado: node {} nao encontrado.", event.nodeId()));
	}

	@Transactional(readOnly = true)
	public void provisionNode(ArduinoNode node) {
		List<Device> devices = deviceRepository.findAllByNodeIdOrderByPinAsc(node.getId());
		String payload = buildPayload(devices);
		commandPublisher.sendProvision(node.getHouse().getId(), node.getId(), payload);
		log.debug("Provision enviado para node={} ({} dispositivos).", node.getId(), devices.size());
	}

	public String buildPayload(List<Device> devices) {
		ObjectNode root = objectMapper.createObjectNode();
		ArrayNode array = root.putArray("devices");
		for (Device device : devices) {
			ObjectNode item = array.addObject();
			item.put("id", device.getId());
			item.put("pin", device.getPin());
			item.put("invertRelay", extractInvertRelay(device.getConfig()));
		}
		try {
			return objectMapper.writeValueAsString(root);
		} catch (JsonProcessingException ex) {
			log.warn("Falha ao serializar provision payload. Enviando lista vazia.", ex);
			return "{\"devices\":[]}";
		}
	}

	private boolean extractInvertRelay(String config) {
		if (config == null || config.isBlank()) {
			return false;
		}
		try {
			JsonNode node = objectMapper.readTree(config);
			return node.path("invertRelay").asBoolean(false);
		} catch (JsonProcessingException ex) {
			return false;
		}
	}
}
