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

import com.br.casa.models.House;
import com.br.casa.request.HouseRequest;
import com.br.casa.response.HouseResponse;
import com.br.casa.service.HouseService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/houses")
@Validated
@Tag(name = "House", description = "Endpoints para gerenciamento das casas do usuario autenticado.")
public class HouseController {

	private final HouseService houseService;

	public HouseController(HouseService houseService) {
		this.houseService = houseService;
	}

	@Operation(summary = "Listar casas do usuario autenticado")
	@ApiResponses(@ApiResponse(responseCode = "200", description = "Casas listadas com sucesso"))
	@GetMapping
	public ResponseEntity<List<HouseResponse>> findAll() {
		return ResponseEntity.ok(houseService.findAllForLoggedUser().stream().map(HouseResponse::new).toList());
	}

	@Operation(summary = "Buscar casa por ID")
	@ApiResponses({ @ApiResponse(responseCode = "200", description = "Casa encontrada"),
			@ApiResponse(responseCode = "404", description = "Casa nao encontrada", content = @Content) })
	@GetMapping("/{id}")
	public ResponseEntity<HouseResponse> findById(
			@Parameter(description = "ID da casa", required = true) @PathVariable Long id) {
		House house = houseService.findById(id);
		return ResponseEntity.ok(new HouseResponse(house));
	}

	@Operation(summary = "Criar uma nova casa")
	@ApiResponse(responseCode = "201", description = "Casa criada com sucesso")
	@PostMapping
	public ResponseEntity<HouseResponse> create(@RequestBody @Valid HouseRequest request) {
		House created = houseService.create(request);
		return ResponseEntity.status(201).body(new HouseResponse(created));
	}

	@Operation(summary = "Atualizar uma casa existente")
	@PutMapping("/{id}")
	public ResponseEntity<HouseResponse> update(@PathVariable Long id, @RequestBody @Valid HouseRequest request) {
		House updated = houseService.update(id, request);
		return ResponseEntity.ok(new HouseResponse(updated));
	}

	@Operation(summary = "Marcar a casa como padrao do usuario")
	@PatchMapping("/{id}/default")
	public ResponseEntity<HouseResponse> setAsDefault(@PathVariable Long id) {
		return ResponseEntity.ok(new HouseResponse(houseService.setAsDefault(id)));
	}

	@Operation(summary = "Remover uma casa")
	@ApiResponse(responseCode = "204", description = "Casa removida com sucesso")
	@DeleteMapping("/{id}")
	public ResponseEntity<Void> delete(@PathVariable Long id) {
		houseService.delete(id);
		return ResponseEntity.noContent().build();
	}
}
