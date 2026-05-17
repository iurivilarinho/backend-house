package com.br.casa.mqtt;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import com.br.casa.models.ArduinoNode;
import com.br.casa.models.Device;
import com.br.casa.models.DeviceType;
import com.br.casa.models.House;
import com.br.casa.models.User;
import com.br.casa.repository.ArduinoNodeRepository;
import com.br.casa.repository.DeviceRepository;
import com.br.casa.request.ArduinoNodeRequest;
import com.br.casa.request.HouseRequest;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

@ExtendWith(MockitoExtension.class)
class DeviceProvisioningServiceTest {

	@Mock
	private DeviceRepository deviceRepository;

	@Mock
	private ArduinoNodeRepository nodeRepository;

	@Mock
	private DeviceCommandPublisher commandPublisher;

	@Spy
	private ObjectMapper objectMapper = new ObjectMapper();

	@InjectMocks
	private DeviceProvisioningService provisioningService;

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
		nReq.setName("Node");
		nReq.setMac("AA:BB:CC:DD:EE:01");
		node = new ArduinoNode(house, nReq);
		setId(node, 20L);
	}

	@Test
	void buildPayloadIncludesAllDevicesWithInvertRelayFromConfig() throws Exception {
		Device d1 = buildDevice(101L, 22, null);
		Device d2 = buildDevice(102L, 23, "{\"invertRelay\":true}");
		Device d3 = buildDevice(103L, 24, "{\"invertRelay\":false,\"maxWatts\":60}");

		String payload = provisioningService.buildPayload(List.of(d1, d2, d3));

		JsonNode parsed = objectMapper.readTree(payload);
		JsonNode devices = parsed.path("devices");

		assertThat(devices.isArray()).isTrue();
		assertThat(devices).hasSize(3);

		assertThat(devices.get(0).get("id").asLong()).isEqualTo(101L);
		assertThat(devices.get(0).get("pin").asInt()).isEqualTo(22);
		assertThat(devices.get(0).get("invertRelay").asBoolean()).isFalse();

		assertThat(devices.get(1).get("id").asLong()).isEqualTo(102L);
		assertThat(devices.get(1).get("invertRelay").asBoolean()).isTrue();

		assertThat(devices.get(2).get("id").asLong()).isEqualTo(103L);
		assertThat(devices.get(2).get("invertRelay").asBoolean()).isFalse();
	}

	@Test
	void buildPayloadIgnoresMalformedConfig() throws Exception {
		Device d = buildDevice(101L, 22, "not-json");

		String payload = provisioningService.buildPayload(List.of(d));

		JsonNode parsed = objectMapper.readTree(payload);
		assertThat(parsed.path("devices").get(0).get("invertRelay").asBoolean()).isFalse();
	}

	@Test
	void provisionNodePublishesPayloadToCorrectTopic() {
		Device d = buildDevice(101L, 22, "{\"invertRelay\":true}");
		when(deviceRepository.findAllByNodeIdOrderByPinAsc(20L)).thenReturn(List.of(d));

		provisioningService.provisionNode(node);

		ArgumentCaptor<String> payloadCaptor = ArgumentCaptor.forClass(String.class);
		verify(commandPublisher).sendProvision(eq(10L), eq(20L), payloadCaptor.capture());
		assertThat(payloadCaptor.getValue()).contains("\"id\":101").contains("\"pin\":22")
				.contains("\"invertRelay\":true");
	}

	@Test
	void provisionNodeWithoutDevicesSendsEmptyList() {
		when(deviceRepository.findAllByNodeIdOrderByPinAsc(20L)).thenReturn(List.of());

		provisioningService.provisionNode(node);

		verify(commandPublisher).sendProvision(10L, 20L, "{\"devices\":[]}");
	}

	@Test
	void onProvisioningRequestedIgnoresMissingNode() {
		when(nodeRepository.findById(999L)).thenReturn(Optional.empty());

		provisioningService.onProvisioningRequested(new NodeProvisioningRequestedEvent(999L));

		verifyNoInteractions(commandPublisher);
	}

	private Device buildDevice(Long id, int pin, String config) {
		Device d = new Device(house, null, node, pin, "Device " + id, DeviceType.LIGHT, config);
		setId(d, id);
		return d;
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
