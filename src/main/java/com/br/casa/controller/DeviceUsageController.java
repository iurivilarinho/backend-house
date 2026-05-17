package com.br.casa.controller;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.br.casa.response.DeviceUsageResponse;
import com.br.casa.service.DeviceUsageService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/houses/{houseId}/devices/{deviceId}/usage")
@Validated
@Tag(name = "Device Usage", description = "Consumo e tempo ligado de um dispositivo em um periodo.")
public class DeviceUsageController {

	private final DeviceUsageService usageService;

	public DeviceUsageController(DeviceUsageService usageService) {
		this.usageService = usageService;
	}

	@Operation(summary = "Calcular consumo no periodo",
			description = "Reconstroi os intervalos ligados a partir do historico de eventos do dispositivo e calcula tempo total, ciclos e kWh estimado (quando powerWatts esta cadastrado).")
	@GetMapping
	public ResponseEntity<DeviceUsageResponse> calculate(@PathVariable Long houseId, @PathVariable Long deviceId,
			@Parameter(description = "Inicio do periodo. Default: hoje 00:00.")
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
			@Parameter(description = "Fim do periodo. Default: agora.")
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to) {
		LocalDateTime effectiveFrom = from != null ? from : LocalDate.now().atStartOfDay();
		LocalDateTime effectiveTo = to != null ? to : LocalDateTime.now();
		if (effectiveTo.isBefore(effectiveFrom)) {
			effectiveTo = effectiveFrom.toLocalDate().atTime(LocalTime.MAX);
		}
		return ResponseEntity.ok(usageService.calculate(houseId, deviceId, effectiveFrom, effectiveTo));
	}
}
