package com.br.casa.service;

import java.util.List;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.br.casa.models.ArduinoNode;
import com.br.casa.models.Device;
import com.br.casa.models.DeviceEvent;
import com.br.casa.models.DeviceEventOrigin;
import com.br.casa.models.DeviceType;
import com.br.casa.models.House;
import com.br.casa.models.Room;
import com.br.casa.mqtt.DeviceCommandPublisher;
import com.br.casa.mqtt.NodeProvisioningRequestedEvent;
import com.br.casa.repository.DeviceEventRepository;
import com.br.casa.repository.DeviceRepository;
import com.br.casa.request.DeviceRequest;
import com.br.casa.specification.DeviceSpecification;

import jakarta.persistence.EntityNotFoundException;

@Service
public class DeviceService {

	private final DeviceRepository deviceRepository;
	private final DeviceEventRepository eventRepository;
	private final HouseService houseService;
	private final RoomService roomService;
	private final ArduinoNodeService nodeService;
	private final DeviceCommandPublisher commandPublisher;
	private final ApplicationEventPublisher eventPublisher;

	public DeviceService(DeviceRepository deviceRepository, DeviceEventRepository eventRepository,
			HouseService houseService, RoomService roomService, ArduinoNodeService nodeService,
			DeviceCommandPublisher commandPublisher, ApplicationEventPublisher eventPublisher) {
		this.deviceRepository = deviceRepository;
		this.eventRepository = eventRepository;
		this.houseService = houseService;
		this.roomService = roomService;
		this.nodeService = nodeService;
		this.commandPublisher = commandPublisher;
		this.eventPublisher = eventPublisher;
	}

	@Transactional(readOnly = true)
	public List<Device> findAllByHouse(Long houseId, Long roomId, Long nodeId, List<DeviceType> types,
			String search) {
		houseService.findById(houseId);
		Specification<Device> spec = Specification.where(DeviceSpecification.ofHouse(houseId))
				.and(DeviceSpecification.ofRoom(roomId))
				.and(DeviceSpecification.ofNode(nodeId))
				.and(DeviceSpecification.ofTypes(types))
				.and(DeviceSpecification.nameOrRoomNameContains(search));
		return deviceRepository.findAll(spec);
	}

	@Transactional(readOnly = true)
	public Device findById(Long houseId, Long deviceId) {
		houseService.findById(houseId);
		Device device = deviceRepository.findById(deviceId)
				.orElseThrow(() -> new EntityNotFoundException("Dispositivo nao encontrado para o ID: " + deviceId));
		if (!device.getHouse().getId().equals(houseId)) {
			throw new EntityNotFoundException("Dispositivo nao encontrado para o ID: " + deviceId);
		}
		return device;
	}

	@Transactional
	public Device create(Long houseId, DeviceRequest request) {
		House house = houseService.findById(houseId);
		ArduinoNode node = nodeService.findById(houseId, request.getNodeId());
		Room room = request.getRoomId() != null ? roomService.findById(houseId, request.getRoomId()) : null;

		validatePinFree(node.getId(), request.getPin(), null);

		Device device = new Device(house, room, node, request.getPin(), request.getName().trim(), request.getType(),
				request.getConfig());
		device.setPowerWatts(request.getPowerWatts());
		device.setVoltageVolts(request.getVoltageVolts());
		Device saved = deviceRepository.save(device);
		requestProvisioning(node.getId());
		return saved;
	}

	@Transactional
	public Device update(Long houseId, Long deviceId, DeviceRequest request) {
		Device device = findById(houseId, deviceId);
		Long previousNodeId = device.getNode().getId();
		ArduinoNode node = nodeService.findById(houseId, request.getNodeId());
		Room room = request.getRoomId() != null ? roomService.findById(houseId, request.getRoomId()) : null;

		validatePinFree(node.getId(), request.getPin(), device.getId());

		device.setNode(node);
		device.setRoom(room);
		device.setPin(request.getPin());
		device.setName(request.getName().trim());
		device.setType(request.getType());
		if (request.getConfig() != null) {
			device.setConfig(request.getConfig());
		}
		device.setPowerWatts(request.getPowerWatts());
		device.setVoltageVolts(request.getVoltageVolts());
		Device saved = deviceRepository.save(device);

		requestProvisioning(node.getId());
		if (!previousNodeId.equals(node.getId())) {
			requestProvisioning(previousNodeId);
		}
		return saved;
	}

	@Transactional
	public void delete(Long houseId, Long deviceId) {
		Device device = findById(houseId, deviceId);
		Long nodeId = device.getNode().getId();
		deviceRepository.delete(device);
		requestProvisioning(nodeId);
	}

	@Transactional
	public DeviceEvent sendCommand(Long houseId, Long deviceId, String payloadJson, DeviceEventOrigin origin) {
		Device device = findById(houseId, deviceId);
		DeviceEvent event = new DeviceEvent(device, origin != null ? origin : DeviceEventOrigin.APP, payloadJson);
		DeviceEvent persisted = eventRepository.save(event);
		commandPublisher.sendCommand(device, payloadJson);
		return persisted;
	}

	private void validatePinFree(Long nodeId, Integer pin, Long ignoreDeviceId) {
		deviceRepository.findByNodeIdAndPin(nodeId, pin).ifPresent(existing -> {
			if (ignoreDeviceId == null || !existing.getId().equals(ignoreDeviceId)) {
				throw new DataIntegrityViolationException(
						"O pino " + pin + " ja esta em uso pelo dispositivo '" + existing.getName() + "'.");
			}
		});
	}

	private void requestProvisioning(Long nodeId) {
		eventPublisher.publishEvent(new NodeProvisioningRequestedEvent(nodeId));
	}
}
