package com.br.casa.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.br.casa.models.ArduinoNode;
import com.br.casa.models.Device;
import com.br.casa.models.DeviceEvent;
import com.br.casa.models.DeviceEventOrigin;
import com.br.casa.models.DeviceType;
import com.br.casa.models.House;
import com.br.casa.models.User;
import com.br.casa.repository.DeviceEventRepository;
import com.br.casa.request.ArduinoNodeRequest;
import com.br.casa.request.HouseRequest;
import com.br.casa.response.DeviceUsageResponse;
import com.fasterxml.jackson.databind.ObjectMapper;

@ExtendWith(MockitoExtension.class)
class DeviceUsageServiceTest {

	@Mock
	private DeviceService deviceService;

	@Mock
	private DeviceEventRepository eventRepository;

	private final ObjectMapper objectMapper = new ObjectMapper();

	@InjectMocks
	private DeviceUsageService usageService;

	private Device device;

	@BeforeEach
	void setUp() {
		User user = new User();
		setId(user, 1L);
		HouseRequest hReq = new HouseRequest();
		hReq.setName("House");
		House house = new House(user, hReq, true);
		setId(house, 10L);
		ArduinoNodeRequest nReq = new ArduinoNodeRequest();
		nReq.setName("Node");
		nReq.setMac("AA:BB:CC:DD:EE:01");
		ArduinoNode node = new ArduinoNode(house, nReq);
		setId(node, 100L);
		device = new Device(house, null, node, 22, "Lampada", DeviceType.LIGHT, null);
		device.setPowerWatts(60);
		setId(device, 500L);
		usageService = new DeviceUsageService(deviceService, eventRepository, objectMapper);
	}

	@Test
	void calculatesSecondsAndKWhForSingleCompleteCycle() {
		LocalDateTime from = LocalDateTime.of(2026, 5, 1, 0, 0);
		LocalDateTime to = LocalDateTime.of(2026, 5, 1, 23, 59, 59);
		List<DeviceEvent> events = new ArrayList<>();
		events.add(event(LocalDateTime.of(2026, 5, 1, 10, 0), "{\"on\":true}"));
		events.add(event(LocalDateTime.of(2026, 5, 1, 12, 0), "{\"on\":false}"));

		when(deviceService.findById(10L, 500L)).thenReturn(device);
		when(eventRepository.findAll(any(org.springframework.data.jpa.domain.Specification.class))).thenReturn(events);

		DeviceUsageResponse usage = usageService.calculate(10L, 500L, from, to);

		assertThat(usage.getSecondsOn()).isEqualTo(2 * 3600L);
		assertThat(usage.getCycles()).isEqualTo(1);
		assertThat(usage.getKWh()).isEqualTo(60 * 2.0 / 1000.0, org.assertj.core.data.Offset.offset(1e-9));
	}

	@Test
	void treatsOpenIntervalAsOnUntilEndOfPeriod() {
		LocalDateTime from = LocalDateTime.of(2026, 5, 1, 0, 0);
		LocalDateTime to = LocalDateTime.of(2026, 5, 1, 12, 0);
		List<DeviceEvent> events = new ArrayList<>();
		events.add(event(LocalDateTime.of(2026, 5, 1, 8, 0), "{\"on\":true}"));

		when(deviceService.findById(10L, 500L)).thenReturn(device);
		when(eventRepository.findAll(any(org.springframework.data.jpa.domain.Specification.class))).thenReturn(events);

		DeviceUsageResponse usage = usageService.calculate(10L, 500L, from, to);

		assertThat(usage.getSecondsOn()).isEqualTo(4 * 3600L);
		assertThat(usage.getCycles()).isEqualTo(1);
	}

	@Test
	void clampsIntervalsToRequestedPeriod() {
		LocalDateTime from = LocalDateTime.of(2026, 5, 2, 0, 0);
		LocalDateTime to = LocalDateTime.of(2026, 5, 2, 23, 59, 59);
		List<DeviceEvent> events = new ArrayList<>();
		events.add(event(LocalDateTime.of(2026, 5, 1, 22, 0), "{\"on\":true}"));
		events.add(event(LocalDateTime.of(2026, 5, 2, 2, 0), "{\"on\":false}"));

		when(deviceService.findById(10L, 500L)).thenReturn(device);
		when(eventRepository.findAll(any(org.springframework.data.jpa.domain.Specification.class))).thenReturn(events);

		DeviceUsageResponse usage = usageService.calculate(10L, 500L, from, to);

		assertThat(usage.getSecondsOn()).isEqualTo(2 * 3600L);
		assertThat(usage.getCycles()).isEqualTo(1);
	}

	@Test
	void returnsNullKWhWhenPowerNotConfigured() {
		device.setPowerWatts(null);
		LocalDateTime from = LocalDateTime.of(2026, 5, 1, 0, 0);
		LocalDateTime to = LocalDateTime.of(2026, 5, 1, 23, 59, 59);
		List<DeviceEvent> events = new ArrayList<>();
		events.add(event(LocalDateTime.of(2026, 5, 1, 10, 0), "{\"on\":true}"));
		events.add(event(LocalDateTime.of(2026, 5, 1, 11, 0), "{\"on\":false}"));

		when(deviceService.findById(10L, 500L)).thenReturn(device);
		when(eventRepository.findAll(any(org.springframework.data.jpa.domain.Specification.class))).thenReturn(events);

		DeviceUsageResponse usage = usageService.calculate(10L, 500L, from, to);

		assertThat(usage.getKWh()).isNull();
		assertThat(usage.getSecondsOn()).isEqualTo(3600L);
		assertThat(usage.getDaily()).hasSize(1);
		assertThat(usage.getDaily().get(0).getKWh()).isNull();
	}

	@Test
	void ignoresEventsWithoutOnFlag() {
		LocalDateTime from = LocalDateTime.of(2026, 5, 1, 0, 0);
		LocalDateTime to = LocalDateTime.of(2026, 5, 1, 23, 59, 59);
		List<DeviceEvent> events = new ArrayList<>();
		events.add(event(LocalDateTime.of(2026, 5, 1, 9, 0), "{\"brightness\":80}"));
		events.add(event(LocalDateTime.of(2026, 5, 1, 10, 0), "{\"on\":true}"));
		events.add(event(LocalDateTime.of(2026, 5, 1, 10, 30), "{\"brightness\":40}"));
		events.add(event(LocalDateTime.of(2026, 5, 1, 11, 0), "{\"on\":false}"));

		when(deviceService.findById(10L, 500L)).thenReturn(device);
		when(eventRepository.findAll(any(org.springframework.data.jpa.domain.Specification.class))).thenReturn(events);

		DeviceUsageResponse usage = usageService.calculate(10L, 500L, from, to);

		assertThat(usage.getSecondsOn()).isEqualTo(3600L);
		assertThat(usage.getCycles()).isEqualTo(1);
	}

	@Test
	void breakdownSplitsIntervalAcrossDays() {
		LocalDateTime from = LocalDateTime.of(2026, 5, 1, 0, 0);
		LocalDateTime to = LocalDateTime.of(2026, 5, 3, 23, 59, 59);
		List<DeviceEvent> events = new ArrayList<>();
		events.add(event(LocalDateTime.of(2026, 5, 1, 23, 0), "{\"on\":true}"));
		events.add(event(LocalDateTime.of(2026, 5, 2, 2, 0), "{\"on\":false}"));

		when(deviceService.findById(10L, 500L)).thenReturn(device);
		when(eventRepository.findAll(any(org.springframework.data.jpa.domain.Specification.class))).thenReturn(events);

		DeviceUsageResponse usage = usageService.calculate(10L, 500L, from, to);

		assertThat(usage.getDaily()).hasSize(3);
		assertThat(usage.getDaily().get(0).getSecondsOn()).isEqualTo(3600L);
		assertThat(usage.getDaily().get(1).getSecondsOn()).isEqualTo(2 * 3600L);
		assertThat(usage.getDaily().get(2).getSecondsOn()).isEqualTo(0L);
	}

	private DeviceEvent event(LocalDateTime when, String payload) {
		DeviceEvent ev = new DeviceEvent(device, DeviceEventOrigin.APP, payload);
		setField(ev, "occurredAt", when);
		return ev;
	}

	private static void setId(Object obj, Long id) {
		setField(obj, "id", id);
	}

	private static void setField(Object obj, String name, Object value) {
		try {
			java.lang.reflect.Field field = obj.getClass().getDeclaredField(name);
			field.setAccessible(true);
			field.set(obj, value);
		} catch (ReflectiveOperationException ex) {
			throw new RuntimeException(ex);
		}
	}
}
