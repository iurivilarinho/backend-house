package com.br.casa.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;

import com.br.casa.models.ArduinoNode;
import com.br.casa.models.Device;
import com.br.casa.models.DeviceEvent;
import com.br.casa.models.DeviceEventOrigin;
import com.br.casa.models.DeviceType;
import com.br.casa.models.House;
import com.br.casa.models.Room;
import com.br.casa.models.User;
import com.br.casa.mqtt.DeviceCommandPublisher;
import com.br.casa.mqtt.NodeProvisioningRequestedEvent;
import com.br.casa.repository.DeviceEventRepository;
import com.br.casa.repository.DeviceRepository;
import com.br.casa.request.ArduinoNodeRequest;
import com.br.casa.request.DeviceRequest;
import com.br.casa.request.HouseRequest;
import com.br.casa.request.RoomRequest;

import jakarta.persistence.EntityNotFoundException;

@ExtendWith(MockitoExtension.class)
class DeviceServiceTest {

	@Mock
	private DeviceRepository deviceRepository;

	@Mock
	private DeviceEventRepository eventRepository;

	@Mock
	private HouseService houseService;

	@Mock
	private RoomService roomService;

	@Mock
	private ArduinoNodeService nodeService;

	@Mock
	private DeviceCommandPublisher commandPublisher;

	@Mock
	private ApplicationEventPublisher applicationEventPublisher;

	@InjectMocks
	private DeviceService deviceService;

	private House house;
	private ArduinoNode node;

	@BeforeEach
	void setUp() {
		User user = new User();
		setId(user, 1L);
		HouseRequest hReq = new HouseRequest();
		hReq.setName("House");
		house = new House(user, hReq, true);
		setId(house, 10L);
		ArduinoNodeRequest nReq = new ArduinoNodeRequest();
		nReq.setName("Node sala");
		nReq.setMac("AA:BB:CC:DD:EE:01");
		node = new ArduinoNode(house, nReq);
		setId(node, 100L);
	}

	@Test
	void sendCommandPublishesAndPersistsEvent() {
		Device device = buildDevice(500L, 22);
		when(houseService.findById(10L)).thenReturn(house);
		when(deviceRepository.findById(500L)).thenReturn(Optional.of(device));
		when(eventRepository.save(any(DeviceEvent.class))).thenAnswer(inv -> inv.getArgument(0));

		DeviceEvent event = deviceService.sendCommand(10L, 500L, "{\"on\":true}", DeviceEventOrigin.APP);

		assertThat(event.getOrigin()).isEqualTo(DeviceEventOrigin.APP);
		assertThat(event.getPayload()).isEqualTo("{\"on\":true}");

		ArgumentCaptor<DeviceEvent> captor = ArgumentCaptor.forClass(DeviceEvent.class);
		verify(eventRepository).save(captor.capture());
		assertThat(captor.getValue().getDevice()).isSameAs(device);

		verify(commandPublisher).sendCommand(device, "{\"on\":true}");
		verifyNoInteractions(applicationEventPublisher);
	}

	@Test
	void createFailsWhenPinAlreadyInUseByAnotherDevice() {
		Device existing = buildDevice(999L, 22);
		when(houseService.findById(10L)).thenReturn(house);
		when(nodeService.findById(10L, 100L)).thenReturn(node);
		when(deviceRepository.findByNodeIdAndPin(eq(100L), eq(22))).thenReturn(Optional.of(existing));

		DeviceRequest request = new DeviceRequest();
		request.setName("New light");
		request.setType(DeviceType.LIGHT);
		request.setNodeId(100L);
		request.setPin(22);

		assertThatThrownBy(() -> deviceService.create(10L, request))
				.isInstanceOf(DataIntegrityViolationException.class)
				.hasMessageContaining("pino 22");

		verify(deviceRepository, never()).save(any(Device.class));
		verifyNoInteractions(applicationEventPublisher);
	}

	@Test
	void createSucceedsWhenPinIsFreeAndRequestsProvisioning() {
		when(houseService.findById(10L)).thenReturn(house);
		when(nodeService.findById(10L, 100L)).thenReturn(node);
		when(deviceRepository.findByNodeIdAndPin(100L, 23)).thenReturn(Optional.empty());
		when(deviceRepository.save(any(Device.class))).thenAnswer(inv -> inv.getArgument(0));

		DeviceRequest request = new DeviceRequest();
		request.setName("Kitchen light");
		request.setType(DeviceType.LIGHT);
		request.setNodeId(100L);
		request.setPin(23);
		request.setConfig("{\"invertRelay\":true}");

		Device created = deviceService.create(10L, request);

		assertThat(created.getName()).isEqualTo("Kitchen light");
		assertThat(created.getPin()).isEqualTo(23);
		assertThat(created.getConfig()).isEqualTo("{\"invertRelay\":true}");
		assertThat(created.getType()).isEqualTo(DeviceType.LIGHT);

		verify(applicationEventPublisher).publishEvent(new NodeProvisioningRequestedEvent(100L));
	}

	@Test
	void updateProvisionsBothOldAndNewNodeWhenNodeChanges() {
		ArduinoNode newNode = buildNode(200L, "Node cozinha", "AA:BB:CC:DD:EE:02");
		Device device = buildDevice(500L, 22);

		when(houseService.findById(10L)).thenReturn(house);
		when(deviceRepository.findById(500L)).thenReturn(Optional.of(device));
		when(nodeService.findById(10L, 200L)).thenReturn(newNode);
		when(deviceRepository.findByNodeIdAndPin(200L, 24)).thenReturn(Optional.empty());
		when(deviceRepository.save(any(Device.class))).thenAnswer(inv -> inv.getArgument(0));

		DeviceRequest request = new DeviceRequest();
		request.setName("Moved light");
		request.setType(DeviceType.LIGHT);
		request.setNodeId(200L);
		request.setPin(24);

		Device updated = deviceService.update(10L, 500L, request);

		assertThat(updated.getNode()).isEqualTo(newNode);
		assertThat(updated.getPin()).isEqualTo(24);

		ArgumentCaptor<NodeProvisioningRequestedEvent> captor =
				ArgumentCaptor.forClass(NodeProvisioningRequestedEvent.class);
		verify(applicationEventPublisher, times(2)).publishEvent(captor.capture());
		assertThat(captor.getAllValues()).extracting(NodeProvisioningRequestedEvent::nodeId)
				.containsExactly(200L, 100L);
	}

	@Test
	void updateProvisionsSingleNodeWhenNodeUnchanged() {
		Device device = buildDevice(500L, 22);

		when(houseService.findById(10L)).thenReturn(house);
		when(deviceRepository.findById(500L)).thenReturn(Optional.of(device));
		when(nodeService.findById(10L, 100L)).thenReturn(node);
		when(deviceRepository.findByNodeIdAndPin(100L, 22)).thenReturn(Optional.of(device));
		when(deviceRepository.save(any(Device.class))).thenAnswer(inv -> inv.getArgument(0));

		DeviceRequest request = new DeviceRequest();
		request.setName("Renamed");
		request.setType(DeviceType.LIGHT);
		request.setNodeId(100L);
		request.setPin(22);

		deviceService.update(10L, 500L, request);

		verify(applicationEventPublisher, times(1)).publishEvent(new NodeProvisioningRequestedEvent(100L));
	}

	@Test
	void deleteRequestsProvisioning() {
		Device device = buildDevice(500L, 22);
		when(houseService.findById(10L)).thenReturn(house);
		when(deviceRepository.findById(500L)).thenReturn(Optional.of(device));

		deviceService.delete(10L, 500L);

		verify(deviceRepository).delete(device);
		verify(applicationEventPublisher).publishEvent(new NodeProvisioningRequestedEvent(100L));
	}

	@Test
	void findByIdThrowsWhenDeviceDoesNotExist() {
		when(houseService.findById(10L)).thenReturn(house);
		when(deviceRepository.findById(404L)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> deviceService.findById(10L, 404L))
				.isInstanceOf(EntityNotFoundException.class)
				.hasMessageContaining("404");
	}

	@Test
	void findByIdThrowsWhenDeviceBelongsToAnotherHouse() {
		Device foreignDevice = buildDevice(500L, 22);
		House otherHouse = buildOtherHouse(99L);
		foreignDevice.setHouse(otherHouse);

		when(houseService.findById(10L)).thenReturn(house);
		when(deviceRepository.findById(500L)).thenReturn(Optional.of(foreignDevice));

		assertThatThrownBy(() -> deviceService.findById(10L, 500L))
				.isInstanceOf(EntityNotFoundException.class);
	}

	private Device buildDevice(Long id, int pin) {
		Device d = new Device(house, null, node, pin, "Light", DeviceType.LIGHT, null);
		setId(d, id);
		return d;
	}

	private ArduinoNode buildNode(Long id, String name, String mac) {
		ArduinoNodeRequest req = new ArduinoNodeRequest();
		req.setName(name);
		req.setMac(mac);
		ArduinoNode n = new ArduinoNode(house, req);
		setId(n, id);
		return n;
	}

	private House buildOtherHouse(Long id) {
		User other = new User();
		setId(other, 2L);
		HouseRequest req = new HouseRequest();
		req.setName("Other");
		House h = new House(other, req, true);
		setId(h, id);
		return h;
	}

	@SuppressWarnings("unused")
	private Room buildRoom(Long id) {
		RoomRequest rReq = new RoomRequest();
		rReq.setName("Room");
		Room r = new Room(house, rReq);
		setId(r, id);
		return r;
	}

	private static void setId(Object obj, Long id) {
		try {
			java.lang.reflect.Field field = obj.getClass().getDeclaredField("id");
			field.setAccessible(true);
			field.set(obj, id);
		} catch (ReflectiveOperationException ex) {
			throw new RuntimeException(ex);
		}
	}
}
