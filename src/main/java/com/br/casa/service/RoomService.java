package com.br.casa.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.br.casa.models.House;
import com.br.casa.models.Room;
import com.br.casa.repository.RoomRepository;
import com.br.casa.request.RoomRequest;

import jakarta.persistence.EntityNotFoundException;

@Service
public class RoomService {

	private final RoomRepository roomRepository;
	private final HouseService houseService;

	public RoomService(RoomRepository roomRepository, HouseService houseService) {
		this.roomRepository = roomRepository;
		this.houseService = houseService;
	}

	@Transactional(readOnly = true)
	public List<Room> findAllByHouse(Long houseId) {
		houseService.findById(houseId);
		return roomRepository.findAllByHouseIdOrderByOrderNumberAscIdAsc(houseId);
	}

	@Transactional(readOnly = true)
	public Room findById(Long houseId, Long roomId) {
		houseService.findById(houseId);
		return roomRepository.findByIdAndHouseId(roomId, houseId)
				.orElseThrow(() -> new EntityNotFoundException("Comodo nao encontrado para o ID: " + roomId));
	}

	@Transactional
	public Room create(Long houseId, RoomRequest request) {
		House house = houseService.findById(houseId);
		Room room = new Room(house, request);
		return roomRepository.save(room);
	}

	@Transactional
	public Room update(Long houseId, Long roomId, RoomRequest request) {
		Room room = findById(houseId, roomId);
		room.apply(request);
		return roomRepository.save(room);
	}

	@Transactional
	public void delete(Long houseId, Long roomId) {
		Room room = findById(houseId, roomId);
		roomRepository.delete(room);
	}
}
