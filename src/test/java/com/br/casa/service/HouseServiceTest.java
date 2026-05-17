package com.br.casa.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

import com.br.casa.models.House;
import com.br.casa.models.User;
import com.br.casa.repository.HouseRepository;
import com.br.casa.request.HouseRequest;

import jakarta.persistence.EntityNotFoundException;

@ExtendWith(MockitoExtension.class)
class HouseServiceTest {

	@Mock
	private HouseRepository houseRepository;

	@Mock
	private UserService userService;

	@InjectMocks
	private HouseService houseService;

	private User user;

	@BeforeEach
	void setUp() {
		user = buildUser(7L);
	}

	@Test
	void firstHouseIsAlwaysDefault() {
		when(userService.findUserLoggedIn()).thenReturn(user);
		when(houseRepository.existsByUserIdAndDefaultHouseTrue(user.getId())).thenReturn(false);
		when(houseRepository.save(any(House.class))).thenAnswer(inv -> inv.getArgument(0));

		HouseRequest request = new HouseRequest();
		request.setName("My House");
		request.setDefaultHouse(false);

		House created = houseService.create(request);

		assertThat(created.isDefaultHouse()).isTrue();
		assertThat(created.getName()).isEqualTo("My House");
		assertThat(created.getUser()).isEqualTo(user);
	}

	@Test
	void creatingHouseAsDefaultDemotesPreviousDefault() {
		House currentDefault = buildHouse(1L, "Old", true);

		when(userService.findUserLoggedIn()).thenReturn(user);
		when(houseRepository.existsByUserIdAndDefaultHouseTrue(user.getId())).thenReturn(true);
		when(houseRepository.findByUserIdAndDefaultHouseTrue(user.getId())).thenReturn(Optional.of(currentDefault));
		when(houseRepository.save(any(House.class))).thenAnswer(inv -> inv.getArgument(0));

		HouseRequest request = new HouseRequest();
		request.setName("New");
		request.setDefaultHouse(true);

		House created = houseService.create(request);

		assertThat(created.isDefaultHouse()).isTrue();
		assertThat(currentDefault.isDefaultHouse()).isFalse();

		ArgumentCaptor<House> captor = ArgumentCaptor.forClass(House.class);
		verify(houseRepository, times(2)).save(captor.capture());
		assertThat(captor.getAllValues()).hasSize(2);
	}

	@Test
	void setAsDefaultSwapsCurrentDefault() {
		House newDefault = buildHouse(2L, "Beach", false);
		House currentDefault = buildHouse(1L, "City", true);

		when(userService.findUserLoggedIn()).thenReturn(user);
		when(houseRepository.findByIdAndUserId(2L, user.getId())).thenReturn(Optional.of(newDefault));
		when(houseRepository.findByUserIdAndDefaultHouseTrue(user.getId())).thenReturn(Optional.of(currentDefault));
		when(houseRepository.save(any(House.class))).thenAnswer(inv -> inv.getArgument(0));

		House result = houseService.setAsDefault(2L);

		assertThat(result.isDefaultHouse()).isTrue();
		assertThat(currentDefault.isDefaultHouse()).isFalse();
	}

	@Test
	void cannotDemoteTheOnlyDefaultHouse() {
		House house = buildHouse(1L, "Only", true);

		when(userService.findUserLoggedIn()).thenReturn(user);
		when(houseRepository.findByIdAndUserId(1L, user.getId())).thenReturn(Optional.of(house));

		HouseRequest request = new HouseRequest();
		request.setName("Only");
		request.setDefaultHouse(false);

		assertThatThrownBy(() -> houseService.update(1L, request))
				.isInstanceOf(DataIntegrityViolationException.class);
	}

	@Test
	void findByIdThrowsWhenHouseDoesNotBelongToUser() {
		when(userService.findUserLoggedIn()).thenReturn(user);
		when(houseRepository.findByIdAndUserId(999L, user.getId())).thenReturn(Optional.empty());

		assertThatThrownBy(() -> houseService.findById(999L))
				.isInstanceOf(EntityNotFoundException.class)
				.hasMessageContaining("999");
	}

	@Test
	void findByIdThrowsWhenNoUserIsLoggedIn() {
		when(userService.findUserLoggedIn()).thenReturn(null);

		assertThatThrownBy(() -> houseService.findById(1L))
				.isInstanceOf(EntityNotFoundException.class);
	}

	private User buildUser(Long id) {
		User u = new User();
		setId(u, id);
		return u;
	}

	private House buildHouse(Long id, String name, boolean defaultHouse) {
		HouseRequest request = new HouseRequest();
		request.setName(name);
		House house = new House(user, request, defaultHouse);
		setId(house, id);
		return house;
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
