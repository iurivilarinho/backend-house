package com.br.casa.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.br.casa.models.DeviceEventOrigin;
import com.br.casa.models.DeviceType;
import com.br.casa.request.DeviceCommandRequest;
import com.br.casa.request.DeviceRequest;
import com.br.casa.response.DeviceEventResponse;
import com.br.casa.response.DeviceResponse;
import com.br.casa.service.DeviceService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/houses/{houseId}/devices")
@Validated
@Tag(name = "Device", description = "Endpoints para CRUD e acionamento de dispositivos.")
public class DeviceController {

	private final DeviceService deviceService;

	public DeviceController(DeviceService deviceService) {
		this.deviceService = deviceService;
	}

	@Operation(summary = "Listar dispositivos da casa (com filtros opcionais)")
	@GetMapping
	public ResponseEntity<List<DeviceResponse>> findAll(@PathVariable Long houseId,
			@RequestParam(required = false) Long roomId,
			@RequestParam(required = false) Long nodeId,
			@RequestParam(required = false) List<DeviceType> type,
			@RequestParam(required = false) String search) {
		return ResponseEntity.ok(deviceService.findAllByHouse(houseId, roomId, nodeId, type, search).stream()
				.map(DeviceResponse::new).toList());
	}

	@Operation(summary = "Buscar dispositivo por ID")
	@GetMapping("/{id}")
	public ResponseEntity<DeviceResponse> findById(@PathVariable Long houseId, @PathVariable Long id) {
		return ResponseEntity.ok(new DeviceResponse(deviceService.findById(houseId, id)));
	}

	@Operation(summary = "Criar dispositivo")
	@PostMapping
	public ResponseEntity<DeviceResponse> create(@PathVariable Long houseId,
			@RequestBody @Valid DeviceRequest request) {
		return ResponseEntity.status(201).body(new DeviceResponse(deviceService.create(houseId, request)));
	}

	@Operation(summary = "Atualizar dispositivo")
	@PutMapping("/{id}")
	public ResponseEntity<DeviceResponse> update(@PathVariable Long houseId, @PathVariable Long id,
			@RequestBody @Valid DeviceRequest request) {
		return ResponseEntity.ok(new DeviceResponse(deviceService.update(houseId, id, request)));
	}

	@Operation(summary = "Remover dispositivo")
	@DeleteMapping("/{id}")
	public ResponseEntity<Void> delete(@PathVariable Long houseId, @PathVariable Long id) {
		deviceService.delete(houseId, id);
		return ResponseEntity.noContent().build();
	}

	@Operation(summary = "Enviar comando ao dispositivo (publica no MQTT)",
			description = "Recebe payload JSON com o estado desejado. Exemplo: {\"on\":true}")
	@PostMapping("/{id}/commands")
	public ResponseEntity<DeviceEventResponse> sendCommand(@PathVariable Long houseId, @PathVariable Long id,
			@RequestBody @Valid DeviceCommandRequest request) {
		return ResponseEntity.status(201).body(new DeviceEventResponse(
				deviceService.sendCommand(houseId, id, request.getPayload(), DeviceEventOrigin.APP)));
	}
}
