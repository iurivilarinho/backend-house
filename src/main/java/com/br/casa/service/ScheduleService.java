package com.br.casa.service;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.br.casa.models.Device;
import com.br.casa.models.Schedule;
import com.br.casa.repository.ScheduleRepository;
import com.br.casa.request.ScheduleRequest;

import jakarta.persistence.EntityNotFoundException;

@Service
public class ScheduleService {

	private final ScheduleRepository scheduleRepository;
	private final DeviceService deviceService;

	public ScheduleService(ScheduleRepository scheduleRepository, DeviceService deviceService) {
		this.scheduleRepository = scheduleRepository;
		this.deviceService = deviceService;
	}

	@Transactional(readOnly = true)
	public List<Schedule> findAllByDevice(Long houseId, Long deviceId) {
		deviceService.findById(houseId, deviceId);
		return scheduleRepository.findAllByDeviceIdOrderByTriggerTimeAsc(deviceId);
	}

	@Transactional(readOnly = true)
	public List<Schedule> findAllByHouse(Long houseId) {
		return scheduleRepository.findAllByDeviceHouseIdOrderByTriggerTimeAsc(houseId);
	}

	@Transactional(readOnly = true)
	public Schedule findById(Long houseId, Long deviceId, Long scheduleId) {
		Device device = deviceService.findById(houseId, deviceId);
		Schedule schedule = scheduleRepository.findById(scheduleId)
				.orElseThrow(() -> new EntityNotFoundException("Rotina nao encontrada para o ID: " + scheduleId));
		if (!schedule.getDevice().getId().equals(device.getId())) {
			throw new EntityNotFoundException("Rotina nao encontrada para o ID: " + scheduleId);
		}
		return schedule;
	}

	@Transactional
	public Schedule create(Long houseId, Long deviceId, ScheduleRequest request) {
		Device device = deviceService.findById(houseId, deviceId);
		validateDates(request);
		Schedule schedule = new Schedule(device, resolveName(request, device), request.getAction(),
				request.getTriggerTime(), request.getDaysOfWeek(), request.getStartDate(), request.getEndDate(),
				request.getActive() == null ? true : request.getActive());
		return scheduleRepository.save(schedule);
	}

	@Transactional
	public Schedule update(Long houseId, Long deviceId, Long scheduleId, ScheduleRequest request) {
		Schedule schedule = findById(houseId, deviceId, scheduleId);
		validateDates(request);
		schedule.setName(resolveName(request, schedule.getDevice()));
		schedule.setAction(request.getAction());
		schedule.setTriggerTime(request.getTriggerTime());
		schedule.setDaysOfWeek(request.getDaysOfWeek());
		schedule.setStartDate(request.getStartDate());
		schedule.setEndDate(request.getEndDate());
		if (request.getActive() != null) {
			schedule.setActive(request.getActive());
		}
		return scheduleRepository.save(schedule);
	}

	@Transactional
	public Schedule setActive(Long houseId, Long deviceId, Long scheduleId, boolean active) {
		Schedule schedule = findById(houseId, deviceId, scheduleId);
		schedule.setActive(active);
		return scheduleRepository.save(schedule);
	}

	@Transactional
	public void delete(Long houseId, Long deviceId, Long scheduleId) {
		Schedule schedule = findById(houseId, deviceId, scheduleId);
		scheduleRepository.delete(schedule);
	}

	@Transactional
	public void markTriggered(Schedule schedule, LocalDateTime when) {
		schedule.setLastTriggeredAt(when);
		scheduleRepository.save(schedule);
	}

	private void validateDates(ScheduleRequest request) {
		if (request.getStartDate() != null && request.getEndDate() != null
				&& request.getEndDate().isBefore(request.getStartDate())) {
			throw new DataIntegrityViolationException("Data final nao pode ser anterior a data inicial.");
		}
	}

	private String resolveName(ScheduleRequest request, Device device) {
		if (request.getName() != null && !request.getName().isBlank()) {
			return request.getName().trim();
		}
		return "Rotina " + device.getName();
	}
}
