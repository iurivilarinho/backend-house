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
import org.springframework.web.bind.annotation.RestController;

import com.br.casa.request.ArduinoNodeRequest;
import com.br.casa.response.ArduinoNodeResponse;
import com.br.casa.service.ArduinoNodeService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/houses/{houseId}/nodes")
@Validated
@Tag(name = "Arduino Node", description = "Endpoints para gerenciar os Arduinos instalados na casa.")
public class ArduinoNodeController {

	private final ArduinoNodeService nodeService;

	public ArduinoNodeController(ArduinoNodeService nodeService) {
		this.nodeService = nodeService;
	}

	@Operation(summary = "Listar nodes da casa")
	@GetMapping
	public ResponseEntity<List<ArduinoNodeResponse>> findAll(@PathVariable Long houseId) {
		return ResponseEntity.ok(nodeService.findAllByHouse(houseId).stream().map(ArduinoNodeResponse::new).toList());
	}

	@Operation(summary = "Buscar node por ID")
	@GetMapping("/{id}")
	public ResponseEntity<ArduinoNodeResponse> findById(@PathVariable Long houseId, @PathVariable Long id) {
		return ResponseEntity.ok(new ArduinoNodeResponse(nodeService.findById(houseId, id)));
	}

	@Operation(summary = "Cadastrar node")
	@PostMapping
	public ResponseEntity<ArduinoNodeResponse> create(@PathVariable Long houseId,
			@RequestBody @Valid ArduinoNodeRequest request) {
		return ResponseEntity.status(201).body(new ArduinoNodeResponse(nodeService.create(houseId, request)));
	}

	@Operation(summary = "Atualizar node")
	@PutMapping("/{id}")
	public ResponseEntity<ArduinoNodeResponse> update(@PathVariable Long houseId, @PathVariable Long id,
			@RequestBody @Valid ArduinoNodeRequest request) {
		return ResponseEntity.ok(new ArduinoNodeResponse(nodeService.update(houseId, id, request)));
	}

	@Operation(summary = "Remover node")
	@DeleteMapping("/{id}")
	public ResponseEntity<Void> delete(@PathVariable Long houseId, @PathVariable Long id) {
		nodeService.delete(houseId, id);
		return ResponseEntity.noContent().build();
	}
}
