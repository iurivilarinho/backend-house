package com.br.casa.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.br.casa.models.Device;
import com.br.casa.models.DeviceEventOrigin;
import com.br.casa.models.Schedule;
import com.br.casa.models.ScheduleAction;
import com.br.casa.repository.ScheduleRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

@Component
public class ScheduleRunner {

	private static final Logger log = LoggerFactory.getLogger(ScheduleRunner.class);

	private final ScheduleRepository scheduleRepository;
	private final ScheduleService scheduleService;
	private final DeviceService deviceService;
	private final ObjectMapper objectMapper;

	public ScheduleRunner(ScheduleRepository scheduleRepository, ScheduleService scheduleService,
			DeviceService deviceService, ObjectMapper objectMapper) {
		this.scheduleRepository = scheduleRepository;
		this.scheduleService = scheduleService;
		this.deviceService = deviceService;
		this.objectMapper = objectMapper;
	}

	@Scheduled(cron = "0 * * * * *")
	@Transactional
	public void tick() {
		LocalDateTime now = LocalDateTime.now();
		LocalDate today = now.toLocalDate();
		int currentMinute = now.getHour() * 60 + now.getMinute();
		List<Schedule> active = scheduleRepository.findAllByActiveTrue();
		for (Schedule schedule : active) {
			if (!schedule.isEligibleFor(today)) {
				continue;
			}
			int scheduleMinute = schedule.getTriggerTime().getHour() * 60 + schedule.getTriggerTime().getMinute();
			if (scheduleMinute != currentMinute) {
				continue;
			}
			if (schedule.getLastTriggeredAt() != null
					&& schedule.getLastTriggeredAt().toLocalDate().equals(today)
					&& sameMinute(schedule.getLastTriggeredAt(), now)) {
				continue;
			}
			fire(schedule, now);
		}
	}

	private boolean sameMinute(LocalDateTime a, LocalDateTime b) {
		return a.getYear() == b.getYear() && a.getMonthValue() == b.getMonthValue()
				&& a.getDayOfMonth() == b.getDayOfMonth() && a.getHour() == b.getHour()
				&& a.getMinute() == b.getMinute();
	}

	private void fire(Schedule schedule, LocalDateTime now) {
		try {
			String payload = buildPayload(schedule);
			deviceService.sendCommand(schedule.getDevice().getHouse().getId(), schedule.getDevice().getId(), payload,
					DeviceEventOrigin.SCHEDULE);
			scheduleService.markTriggered(schedule, now);
			log.info("Schedule {} disparada: device={} payload={}", schedule.getId(),
					schedule.getDevice().getId(), payload);
		} catch (Exception ex) {
			log.error("Falha ao disparar schedule {}: {}", schedule.getId(), ex.getMessage(), ex);
		}
	}

	private String buildPayload(Schedule schedule) {
		ScheduleAction action = schedule.getAction();
		if (action == ScheduleAction.TURN_ON) {
			return "{\"on\":true}";
		}
		if (action == ScheduleAction.TURN_OFF) {
			return "{\"on\":false}";
		}
		Device device = schedule.getDevice();
		boolean currentOn = parseOnFromState(device.getState());
		return currentOn ? "{\"on\":false}" : "{\"on\":true}";
	}

	private boolean parseOnFromState(String state) {
		if (state == null || state.isBlank()) {
			return false;
		}
		try {
			JsonNode node = objectMapper.readTree(state);
			JsonNode on = node.get("on");
			return on != null && on.asBoolean(false);
		} catch (JsonProcessingException ex) {
			return false;
		}
	}
}
