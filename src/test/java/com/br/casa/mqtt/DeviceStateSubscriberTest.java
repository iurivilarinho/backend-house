package com.br.casa.mqtt;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import com.br.casa.models.ArduinoNode;
import com.br.casa.models.Device;
import com.br.casa.models.DeviceType;
import com.br.casa.models.House;
import com.br.casa.models.User;
import com.br.casa.repository.ArduinoNodeRepository;
import com.br.casa.repository.DeviceRepository;
import com.br.casa.request.ArduinoNodeRequest;
import com.br.casa.request.HouseRequest;
import com.br.casa.websocket.HouseEventPublisher;

@ExtendWith(MockitoExtension.class)
class DeviceStateSubscriberTest {

	@Mock
	private DeviceRepository deviceRepository;

	@Mock
	private ArduinoNodeRepository nodeRepository;

	@Mock
	private HouseEventPublisher houseEventPublisher;

	@Mock
	private ApplicationEventPublisher applicationEventPublisher;

	@InjectMocks
	private DeviceStateSubscriber subscriber;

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
	void stateMessageUpdatesDeviceAndBroadcastsWs() {
		Device device = new Device(house, null, node, 22, "Light", DeviceType.LIGHT, null);
		setId(device, 30L);
		when(deviceRepository.findById(30L)).thenReturn(Optional.of(device));

		subscriber.onMessage("casa/10/node/20/state/30", "{\"on\":true}");

		assertThat(device.getState()).isEqualTo("{\"on\":true}");
		verify(deviceRepository).save(device);
		verify(houseEventPublisher).publishDeviceState(10L, 30L, "{\"on\":true}");
		verifyNoInteractions(applicationEventPublisher);
	}

	@Test
	void statusOnlineMarksNodeAndTriggersProvisioning() {
		when(nodeRepository.findById(20L)).thenReturn(Optional.of(node));

		subscriber.onMessage("casa/10/node/20/status", "online");

		assertThat(node.isOnline()).isTrue();
		assertThat(node.getLastConnectedAt()).isNotNull();
		verify(nodeRepository).save(node);
		verify(houseEventPublisher).publishNodeStatus(10L, 20L, true);
		verify(applicationEventPublisher).publishEvent(new NodeProvisioningRequestedEvent(20L));
	}

	@Test
	void statusOnlineAgainDoesNotReprovisionWhenAlreadyOnline() {
		node.setOnline(true);
		when(nodeRepository.findById(20L)).thenReturn(Optional.of(node));

		subscriber.onMessage("casa/10/node/20/status", "online");

		verify(applicationEventPublisher, never()).publishEvent(any());
	}

	@Test
	void statusOfflineMarksNodeOfflineAndDoesNotProvision() {
		node.setOnline(true);
		when(nodeRepository.findById(20L)).thenReturn(Optional.of(node));

		subscriber.onMessage("casa/10/node/20/status", "offline");

		assertThat(node.isOnline()).isFalse();
		verify(houseEventPublisher).publishNodeStatus(10L, 20L, false);
		verify(applicationEventPublisher, never()).publishEvent(any());
	}

	@Test
	void invalidTopicIsIgnored() {
		subscriber.onMessage("foo/bar/baz", "whatever");

		verify(deviceRepository, never()).save(any());
		verify(nodeRepository, never()).save(any());
		verifyNoInteractions(applicationEventPublisher);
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
