package com.br.casa.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Payload para criacao ou atualizacao de uma casa.")
public class HouseRequest {

	@NotBlank(message = "O nome da casa nao pode ser vazio.")
	@Size(max = 100, message = "O nome da casa deve ter no maximo 100 caracteres.")
	@Schema(description = "Nome amigavel.", example = "Casa de Praia")
	private String name;

	@Schema(description = "Indica se a casa deve ser marcada como padrao do usuario.", example = "true")
	private Boolean defaultHouse;

	@DecimalMin(value = "0.0", inclusive = false, message = "Tarifa deve ser maior que zero.")
	@DecimalMax(value = "100.0", message = "Tarifa muito alta.")
	@Schema(description = "Tarifa de energia em R$/kWh paga a concessionaria. Opcional.", example = "0.95")
	private Double kwhTariff;

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public Boolean getDefaultHouse() {
		return defaultHouse;
	}

	public void setDefaultHouse(Boolean defaultHouse) {
		this.defaultHouse = defaultHouse;
	}

	public Double getKwhTariff() {
		return kwhTariff;
	}

	public void setKwhTariff(Double kwhTariff) {
		this.kwhTariff = kwhTariff;
	}
}
