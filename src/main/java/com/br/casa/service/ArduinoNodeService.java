package com.br.casa.service;

import java.util.List;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.br.casa.models.ArduinoNode;
import com.br.casa.models.House;
import com.br.casa.repository.ArduinoNodeRepository;
import com.br.casa.request.ArduinoNodeRequest;

import jakarta.persistence.EntityNotFoundException;

@Service
public class ArduinoNodeService {

	private final ArduinoNodeRepository nodeRepository;
	private final HouseService houseService;

	public ArduinoNodeService(ArduinoNodeRepository nodeRepository, HouseService houseService) {
		this.nodeRepository = nodeRepository;
		this.houseService = houseService;
	}

	@Transactional(readOnly = true)
	public List<ArduinoNode> findAllByHouse(Long houseId) {
		houseService.findById(houseId);
		return nodeRepository.findAllByHouseIdOrderByNameAsc(houseId);
	}

	@Transactional(readOnly = true)
	public ArduinoNode findById(Long houseId, Long nodeId) {
		houseService.findById(houseId);
		return nodeRepository.findByIdAndHouseId(nodeId, houseId)
				.orElseThrow(() -> new EntityNotFoundException("Node nao encontrado para o ID: " + nodeId));
	}

	@Transactional
	public ArduinoNode create(Long houseId, ArduinoNodeRequest request) {
		House house = houseService.findById(houseId);
		String mac = ArduinoNode.normalizeMac(request.getMac());
		if (nodeRepository.existsByMac(mac)) {
			throw new DataIntegrityViolationException("Ja existe um node com o MAC " + mac + ".");
		}
		return nodeRepository.save(new ArduinoNode(house, request));
	}

	@Transactional
	public ArduinoNode update(Long houseId, Long nodeId, ArduinoNodeRequest request) {
		ArduinoNode node = findById(houseId, nodeId);
		String newMac = ArduinoNode.normalizeMac(request.getMac());
		if (!newMac.equals(node.getMac()) && nodeRepository.existsByMac(newMac)) {
			throw new DataIntegrityViolationException("Ja existe um node com o MAC " + newMac + ".");
		}
		node.apply(request);
		return nodeRepository.save(node);
	}

	@Transactional
	public void delete(Long houseId, Long nodeId) {
		ArduinoNode node = findById(houseId, nodeId);
		nodeRepository.delete(node);
	}
}
