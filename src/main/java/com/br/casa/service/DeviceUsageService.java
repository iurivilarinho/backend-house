package com.br.casa.service;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.br.casa.models.Device;
import com.br.casa.models.DeviceEvent;
import com.br.casa.repository.DeviceEventRepository;
import com.br.casa.response.DeviceUsageResponse;
import com.br.casa.response.DeviceUsageResponse.DailyEntry;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

@Service
public class DeviceUsageService {

	private static final Logger log = LoggerFactory.getLogger(DeviceUsageService.class);

	private final DeviceService deviceService;
	private final DeviceEventRepository eventRepository;
	private final ObjectMapper objectMapper;

	public DeviceUsageService(DeviceService deviceService, DeviceEventRepository eventRepository,
			ObjectMapper objectMapper) {
		this.deviceService = deviceService;
		this.eventRepository = eventRepository;
		this.objectMapper = objectMapper;
	}

	@Transactional(readOnly = true)
	public DeviceUsageResponse calculate(Long houseId, Long deviceId, LocalDateTime from, LocalDateTime to) {
		Device device = deviceService.findById(houseId, deviceId);
		LocalDateTime now = LocalDateTime.now();
		LocalDateTime effectiveTo = to.isAfter(now) ? now : to;

		List<DeviceEvent> allEvents = eventRepository.findAll((root, query, cb) -> {
			query.orderBy(cb.asc(root.get("occurredAt")));
			return cb.equal(root.get("device").get("id"), deviceId);
		});

		List<Interval> intervals = reconstructIntervals(allEvents, effectiveTo);

		long secondsOn = 0;
		int cycles = 0;
		for (Interval iv : intervals) {
			LocalDateTime start = iv.start.isBefore(from) ? from : iv.start;
			LocalDateTime end = iv.end.isAfter(effectiveTo) ? effectiveTo : iv.end;
			if (start.isBefore(end)) {
				secondsOn += Duration.between(start, end).getSeconds();
				cycles++;
			}
		}

		Map<LocalDate, Long> perDay = new LinkedHashMap<>();
		LocalDate cursor = from.toLocalDate();
		LocalDate endDay = effectiveTo.toLocalDate();
		while (!cursor.isAfter(endDay)) {
			perDay.put(cursor, 0L);
			cursor = cursor.plusDays(1);
		}
		for (Interval iv : intervals) {
			distributeAcrossDays(iv, from, effectiveTo, perDay);
		}

		Integer powerWatts = device.getPowerWatts();
		Double totalKWh = computeKWh(powerWatts, secondsOn);
		List<DailyEntry> daily = new ArrayList<>();
		for (Map.Entry<LocalDate, Long> entry : perDay.entrySet()) {
			daily.add(new DailyEntry(entry.getKey(), entry.getValue(), computeKWh(powerWatts, entry.getValue())));
		}

		return new DeviceUsageResponse(deviceId, from, effectiveTo, powerWatts, secondsOn, cycles, totalKWh, daily);
	}

	private List<Interval> reconstructIntervals(List<DeviceEvent> events, LocalDateTime fallbackEnd) {
		List<Interval> intervals = new ArrayList<>();
		boolean on = false;
		LocalDateTime onSince = null;
		for (DeviceEvent event : events) {
			Boolean isOn = parseOn(event.getPayload());
			if (isOn == null) {
				continue;
			}
			if (isOn && !on) {
				on = true;
				onSince = event.getOccurredAt();
			} else if (!isOn && on) {
				intervals.add(new Interval(onSince, event.getOccurredAt()));
				on = false;
				onSince = null;
			}
		}
		if (on && onSince != null) {
			intervals.add(new Interval(onSince, fallbackEnd));
		}
		return intervals;
	}

	private void distributeAcrossDays(Interval iv, LocalDateTime from, LocalDateTime to, Map<LocalDate, Long> perDay) {
		LocalDateTime start = iv.start.isBefore(from) ? from : iv.start;
		LocalDateTime end = iv.end.isAfter(to) ? to : iv.end;
		if (!start.isBefore(end)) {
			return;
		}
		LocalDate currentDay = start.toLocalDate();
		while (!currentDay.isAfter(end.toLocalDate())) {
			LocalDateTime dayStart = currentDay.atStartOfDay();
			LocalDateTime dayEnd = currentDay.plusDays(1).atStartOfDay();
			LocalDateTime sliceStart = start.isAfter(dayStart) ? start : dayStart;
			LocalDateTime sliceEnd = end.isBefore(dayEnd) ? end : dayEnd;
			if (sliceStart.isBefore(sliceEnd)) {
				long seconds = Duration.between(sliceStart, sliceEnd).getSeconds();
				perDay.merge(currentDay, seconds, Long::sum);
			}
			currentDay = currentDay.plusDays(1);
		}
	}

	private Boolean parseOn(String payload) {
		if (payload == null || payload.isBlank()) {
			return null;
		}
		try {
			JsonNode node = objectMapper.readTree(payload);
			JsonNode on = node.get("on");
			if (on == null || on.isNull()) {
				return null;
			}
			return on.asBoolean();
		} catch (JsonProcessingException ex) {
			log.debug("Payload de evento ignorado por nao ser JSON valido: {}", payload);
			return null;
		}
	}

	private Double computeKWh(Integer powerWatts, long secondsOn) {
		if (powerWatts == null || powerWatts <= 0) {
			return null;
		}
		double hours = secondsOn / 3600.0;
		double wh = powerWatts * hours;
		return wh / 1000.0;
	}

	private static class Interval {
		final LocalDateTime start;
		final LocalDateTime end;

		Interval(LocalDateTime start, LocalDateTime end) {
			this.start = start;
			this.end = end;
		}
	}
}
