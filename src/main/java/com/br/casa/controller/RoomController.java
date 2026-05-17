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

import com.br.casa.request.RoomRequest;
import com.br.casa.response.RoomResponse;
import com.br.casa.service.RoomService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/houses/{houseId}/rooms")
@Validated
@Tag(name = "Room", description = "Endpoints para gerenciamento dos comodos de uma casa.")
public class RoomController {

	private final RoomService roomService;

	public RoomController(RoomService roomService) {
		this.roomService = roomService;
	}

	@Operation(summary = "Listar comodos da casa")
	@GetMapping
	public ResponseEntity<List<RoomResponse>> findAll(@PathVariable Long houseId) {
		return ResponseEntity.ok(roomService.findAllByHouse(houseId).stream().map(RoomResponse::new).toList());
	}

	@Operation(summary = "Buscar comodo por ID")
	@GetMapping("/{id}")
	public ResponseEntity<RoomResponse> findById(@PathVariable Long houseId, @PathVariable Long id) {
		return ResponseEntity.ok(new RoomResponse(roomService.findById(houseId, id)));
	}

	@Operation(summary = "Criar comodo na casa")
	@PostMapping
	public ResponseEntity<RoomResponse> create(@PathVariable Long houseId, @RequestBody @Valid RoomRequest request) {
		return ResponseEntity.status(201).body(new RoomResponse(roomService.create(houseId, request)));
	}

	@Operation(summary = "Atualizar comodo")
	@PutMapping("/{id}")
	public ResponseEntity<RoomResponse> update(@PathVariable Long houseId, @PathVariable Long id,
			@RequestBody @Valid RoomRequest request) {
		return ResponseEntity.ok(new RoomResponse(roomService.update(houseId, id, request)));
	}

	@Operation(summary = "Remover comodo")
	@DeleteMapping("/{id}")
	public ResponseEntity<Void> delete(@PathVariable Long houseId, @PathVariable Long id) {
		roomService.delete(houseId, id);
		return ResponseEntity.noContent().build();
	}
}
