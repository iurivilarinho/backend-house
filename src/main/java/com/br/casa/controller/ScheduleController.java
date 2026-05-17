package com.br.casa.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.br.casa.request.ScheduleRequest;
import com.br.casa.response.ScheduleResponse;
import com.br.casa.service.ScheduleService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/houses/{houseId}/devices/{deviceId}/schedules")
@Validated
@Tag(name = "Schedule", description = "Rotinas automaticas de um dispositivo.")
public class ScheduleController {

	private final ScheduleService scheduleService;

	public ScheduleController(ScheduleService scheduleService) {
		this.scheduleService = scheduleService;
	}

	@Operation(summary = "Listar rotinas do dispositivo")
	@GetMapping
	public ResponseEntity<List<ScheduleResponse>> findAll(@PathVariable Long houseId,
			@PathVariable Long deviceId) {
		return ResponseEntity.ok(
				scheduleService.findAllByDevice(houseId, deviceId).stream().map(ScheduleResponse::new).toList());
	}

	@Operation(summary = "Buscar rotina por ID")
	@GetMapping("/{id}")
	public ResponseEntity<ScheduleResponse> findById(@PathVariable Long houseId, @PathVariable Long deviceId,
			@PathVariable Long id) {
		return ResponseEntity.ok(new ScheduleResponse(scheduleService.findById(houseId, deviceId, id)));
	}

	@Operation(summary = "Criar rotina")
	@PostMapping
	public ResponseEntity<ScheduleResponse> create(@PathVariable Long houseId, @PathVariable Long deviceId,
			@RequestBody @Valid ScheduleRequest request) {
		return ResponseEntity.status(201)
				.body(new ScheduleResponse(scheduleService.create(houseId, deviceId, request)));
	}

	@Operation(summary = "Atualizar rotina")
	@PutMapping("/{id}")
	public ResponseEntity<ScheduleResponse> update(@PathVariable Long houseId, @PathVariable Long deviceId,
			@PathVariable Long id, @RequestBody @Valid ScheduleRequest request) {
		return ResponseEntity.ok(new ScheduleResponse(scheduleService.update(houseId, deviceId, id, request)));
	}

	@Operation(summary = "Ligar/desligar rotina sem deletar")
	@PatchMapping("/{id}/active/{active}")
	public ResponseEntity<ScheduleResponse> setActive(@PathVariable Long houseId, @PathVariable Long deviceId,
			@PathVariable Long id, @PathVariable Boolean active) {
		return ResponseEntity.ok(new ScheduleResponse(scheduleService.setActive(houseId, deviceId, id, active)));
	}

	@Operation(summary = "Remover rotina")
	@DeleteMapping("/{id}")
	public ResponseEntity<Void> delete(@PathVariable Long houseId, @PathVariable Long deviceId,
			@PathVariable Long id) {
		scheduleService.delete(houseId, deviceId, id);
		return ResponseEntity.noContent().build();
	}
}
