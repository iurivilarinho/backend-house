package com.br.casa.service;

import java.util.List;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.br.casa.models.House;
import com.br.casa.models.User;
import com.br.casa.repository.HouseRepository;
import com.br.casa.request.HouseRequest;

import jakarta.persistence.EntityNotFoundException;

@Service
public class HouseService {

	private final HouseRepository houseRepository;
	private final UserService userService;

	public HouseService(HouseRepository houseRepository, UserService userService) {
		this.houseRepository = houseRepository;
		this.userService = userService;
	}

	@Transactional(readOnly = true)
	public List<House> findAllForLoggedUser() {
		User user = requireLoggedUser();
		return houseRepository.findAllByUserIdOrderByCreatedAtAsc(user.getId());
	}

	@Transactional(readOnly = true)
	public House findByIdForLoggedUser(Long houseId) {
		User user = requireLoggedUser();
		return houseRepository.findByIdAndUserId(houseId, user.getId())
				.orElseThrow(() -> new EntityNotFoundException("Casa nao encontrada para o ID: " + houseId));
	}

	@Transactional(readOnly = true)
	public House findById(Long houseId) {
		return findByIdForLoggedUser(houseId);
	}

	@Transactional
	public House create(HouseRequest request) {
		User user = requireLoggedUser();
		boolean wantsDefault = Boolean.TRUE.equals(request.getDefaultHouse());
		boolean hasNoDefault = !houseRepository.existsByUserIdAndDefaultHouseTrue(user.getId());
		boolean willBeDefault = wantsDefault || hasNoDefault;

		if (willBeDefault && !hasNoDefault) {
			houseRepository.findByUserIdAndDefaultHouseTrue(user.getId()).ifPresent(current -> {
				current.setDefaultHouse(false);
				houseRepository.save(current);
			});
		}

		House house = new House(user, request, willBeDefault);
		return houseRepository.save(house);
	}

	@Transactional
	public House update(Long houseId, HouseRequest request) {
		House house = findByIdForLoggedUser(houseId);
		house.apply(request);

		Boolean newDefault = request.getDefaultHouse();
		if (newDefault != null && newDefault.booleanValue() != house.isDefaultHouse()) {
			if (Boolean.TRUE.equals(newDefault)) {
				setAsDefaultInternal(house);
			} else if (house.isDefaultHouse()) {
				throw new DataIntegrityViolationException(
						"Para desmarcar a casa padrao, marque outra casa como padrao.");
			}
		}

		return houseRepository.save(house);
	}

	@Transactional
	public House setAsDefault(Long houseId) {
		House house = findByIdForLoggedUser(houseId);
		setAsDefaultInternal(house);
		return houseRepository.save(house);
	}

	@Transactional
	public void delete(Long houseId) {
		House house = findByIdForLoggedUser(houseId);
		houseRepository.delete(house);
	}

	private void setAsDefaultInternal(House house) {
		houseRepository.findByUserIdAndDefaultHouseTrue(house.getUser().getId())
				.filter(current -> !current.getId().equals(house.getId()))
				.ifPresent(current -> {
					current.setDefaultHouse(false);
					houseRepository.save(current);
				});
		house.setDefaultHouse(true);
	}

	private User requireLoggedUser() {
		User user = userService.findUserLoggedIn();
		if (user == null) {
			throw new EntityNotFoundException("Usuario nao autenticado.");
		}
		return user;
	}
}
