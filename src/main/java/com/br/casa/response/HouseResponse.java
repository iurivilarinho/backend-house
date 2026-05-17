package com.br.casa.response;

import java.time.LocalDateTime;

import com.br.casa.models.House;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Retorno completo de uma casa.")
public class HouseResponse {

	@Schema(description = "Identificador da casa.", example = "1")
	private Long id;

	@Schema(description = "Nome amigavel.", example = "Casa de Praia")
	private String name;

	@Schema(description = "Indica se e a casa padrao do usuario.", example = "true")
	private boolean defaultHouse;

	@Schema(description = "Tarifa de energia em R$/kWh.", example = "0.95")
	private Double kwhTariff;

	@Schema(description = "Data de criacao.")
	private LocalDateTime createdAt;

	@Schema(description = "Data da ultima atualizacao.")
	private LocalDateTime updatedAt;

	public HouseResponse(House house) {
		this.id = house.getId();
		this.name = house.getName();
		this.defaultHouse = house.isDefaultHouse();
		this.kwhTariff = house.getKwhTariff();
		this.createdAt = house.getCreatedAt();
		this.updatedAt = house.getUpdatedAt();
	}

	public Long getId() {
		return id;
	}

	public String getName() {
		return name;
	}

	public boolean isDefaultHouse() {
		return defaultHouse;
	}

	public Double getKwhTariff() {
		return kwhTariff;
	}

	public LocalDateTime getCreatedAt() {
		return createdAt;
	}

	public LocalDateTime getUpdatedAt() {
		return updatedAt;
	}
}
