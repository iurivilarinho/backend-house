package com.br.casa.service;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.br.casa.models.DeviceEvent;
import com.br.casa.models.DeviceEventOrigin;
import com.br.casa.repository.DeviceEventRepository;
import com.br.casa.specification.DeviceEventSpecification;

@Service
public class DeviceEventService {

	private final DeviceEventRepository repository;
	private final DeviceService deviceService;

	public DeviceEventService(DeviceEventRepository repository, DeviceService deviceService) {
		this.repository = repository;
		this.deviceService = deviceService;
	}

	@Transactional(readOnly = true)
	public Page<DeviceEvent> findAllByDevice(Long houseId, Long deviceId, List<DeviceEventOrigin> origins,
			LocalDateTime start, LocalDateTime end, Pageable pageable) {
		deviceService.findById(houseId, deviceId);
		Specification<DeviceEvent> spec = DeviceEventSpecification.ofDevice(deviceId)
				.and(DeviceEventSpecification.ofOrigins(origins))
				.and(DeviceEventSpecification.between(start, end));
		return repository.findAll(spec, pageable);
	}
}
