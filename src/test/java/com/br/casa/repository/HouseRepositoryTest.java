package com.br.casa.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase.Replace;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import com.br.casa.models.ArduinoNode;
import com.br.casa.models.Device;
import com.br.casa.models.DeviceType;
import com.br.casa.models.House;
import com.br.casa.models.Room;
import com.br.casa.models.User;
import com.br.casa.request.ArduinoNodeRequest;
import com.br.casa.request.HouseRequest;
import com.br.casa.request.RoomRequest;
import com.br.casa.specification.DeviceSpecification;

@DataJpaTest(properties = {
		"spring.datasource.url=jdbc:h2:mem:casa_it;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
		"spring.datasource.driver-class-name=org.h2.Driver",
		"spring.datasource.username=sa",
		"spring.datasource.password=",
		"spring.jpa.database-platform=org.hibernate.dialect.H2Dialect",
		"spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureTestDatabase(replace = Replace.NONE)
class HouseRepositoryTest {

	@Autowired
	private HouseRepository houseRepository;

	@Autowired
	private RoomRepository roomRepository;

	@Autowired
	private ArduinoNodeRepository nodeRepository;

	@Autowired
	private DeviceRepository deviceRepository;

	@Autowired
	private UserRepository userRepository;

	@Test
	void persistsAndQueriesFullHierarchy() {
		User user = new User();
		user.setName("Owner");
		user.setLogin("owner-it");
		user.setEmail("owner@casa.local");
		user.setPassword("hash");
		user.setPasswordLastChanged(LocalDateTime.now());
		user.setRoles(new HashSet<>());
		user.setActive(true);
		user.setRegistrationCompleted(true);
		User saved = userRepository.save(user);

		HouseRequest hReq = new HouseRequest();
		hReq.setName("Beach House");
		House house = houseRepository.save(new House(saved, hReq, true));

		RoomRequest rReq = new RoomRequest();
		rReq.setName("Sala");
		rReq.setIcon("sofa");
		rReq.setOrderNumber(0);
		Room room = roomRepository.save(new Room(house, rReq));

		ArduinoNodeRequest nReq = new ArduinoNodeRequest();
		nReq.setName("Node 1");
		nReq.setMac("AA:BB:CC:DD:EE:01");
		ArduinoNode node = nodeRepository.save(new ArduinoNode(house, nReq));

		Device device = deviceRepository
				.save(new Device(house, room, node, 22, "Luz sala", DeviceType.LIGHT, null));

		assertThat(house.getId()).isNotNull();
		assertThat(device.getId()).isNotNull();
		assertThat(device.getState()).isEqualTo("{\"on\":false}");

		List<House> houses = houseRepository.findAllByUserIdOrderByCreatedAtAsc(saved.getId());
		assertThat(houses).extracting(House::getName).containsExactly("Beach House");

		List<Device> devices = deviceRepository.findAllByHouseIdOrderByNameAsc(house.getId());
		assertThat(devices).hasSize(1);
		assertThat(houseRepository.existsByUserIdAndDefaultHouseTrue(saved.getId())).isTrue();
	}

	/** PLT-025: the device list takes the type repeated; values combine with OR and an empty list is no filter. */
	@Test
	void filtersDevicesByRepeatedTypes() {
		User user = new User();
		user.setName("Owner types");
		user.setLogin("owner-types");
		user.setEmail("types@casa.local");
		user.setPassword("hash");
		user.setPasswordLastChanged(LocalDateTime.now());
		user.setRoles(new HashSet<>());
		user.setActive(true);
		user.setRegistrationCompleted(true);
		User saved = userRepository.save(user);

		HouseRequest hReq = new HouseRequest();
		hReq.setName("Casa dos filtros");
		House house = houseRepository.save(new House(saved, hReq, true));

		RoomRequest rReq = new RoomRequest();
		rReq.setName("Quarto");
		rReq.setIcon("bed");
		rReq.setOrderNumber(0);
		Room room = roomRepository.save(new Room(house, rReq));

		ArduinoNodeRequest nReq = new ArduinoNodeRequest();
		nReq.setName("Node filtros");
		nReq.setMac("AA:BB:CC:DD:EE:02");
		ArduinoNode node = nodeRepository.save(new ArduinoNode(house, nReq));

		deviceRepository.save(new Device(house, room, node, 22, "Luz", DeviceType.LIGHT, null));
		deviceRepository.save(new Device(house, room, node, 23, "Ventilador", DeviceType.FAN, null));
		deviceRepository.save(new Device(house, room, node, 24, "Tomada", DeviceType.OUTLET, null));

		List<Device> lightAndFan = deviceRepository.findAll(DeviceSpecification.ofHouse(house.getId())
				.and(DeviceSpecification.ofTypes(List.of(DeviceType.LIGHT, DeviceType.FAN))));
		assertThat(lightAndFan).extracting(Device::getName).containsExactlyInAnyOrder("Luz", "Ventilador");

		List<Device> onlyOutlet = deviceRepository.findAll(DeviceSpecification.ofHouse(house.getId())
				.and(DeviceSpecification.ofTypes(List.of(DeviceType.OUTLET))));
		assertThat(onlyOutlet).extracting(Device::getName).containsExactly("Tomada");

		List<Device> all = deviceRepository.findAll(DeviceSpecification.ofHouse(house.getId())
				.and(DeviceSpecification.ofTypes(List.of())));
		assertThat(all).hasSize(3);
	}
}
