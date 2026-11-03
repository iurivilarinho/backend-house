package com.br.casa.controller;

import java.time.LocalDateTime;
import java.util.List;

import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.br.casa.models.DeviceEventOrigin;
import com.br.casa.response.DeviceEventResponse;
import com.br.casa.service.DeviceEventService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/houses/{houseId}/devices/{deviceId}/events")
@Validated
@Tag(name = "Device Event", description = "Historico de acionamentos de um dispositivo.")
public class DeviceEventController {

	private final DeviceEventService service;

	public DeviceEventController(DeviceEventService service) {
		this.service = service;
	}

	@Operation(summary = "Listar eventos do dispositivo (paginado, ordem decrescente)")
	@GetMapping
	public ResponseEntity<Page<DeviceEventResponse>> findAll(@PathVariable Long houseId,
			@PathVariable Long deviceId,
			@Parameter(description = "Filtra por origem do acionamento; repetir o parâmetro combina várias.") @RequestParam(required = false) List<DeviceEventOrigin> origin,
			@Parameter(description = "Data e hora inicial (ISO).") @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime start,
			@Parameter(description = "Data e hora final (ISO).") @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime end,
			@ParameterObject @PageableDefault(size = 50, sort = "occurredAt", direction = Sort.Direction.DESC) Pageable pageable) {
		return ResponseEntity.ok(service.findAllByDevice(houseId, deviceId, origin, start, end, pageable)
				.map(DeviceEventResponse::new));
	}
}
