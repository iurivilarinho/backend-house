package com.br.casa.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Payload para criacao ou atualizacao de um comodo.")
public class RoomRequest {

	@NotBlank(message = "O nome do comodo nao pode ser vazio.")
	@Size(max = 100, message = "O nome do comodo deve ter no maximo 100 caracteres.")
	@Schema(description = "Nome do comodo.", example = "Sala")
	private String name;

	@Size(max = 50, message = "O icone deve ter no maximo 50 caracteres.")
	@Schema(description = "Identificador do icone usado pelo app.", example = "sofa")
	private String icon;

	@Schema(description = "Ordem de exibicao na lista.", example = "0")
	private Integer orderNumber;

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public String getIcon() {
		return icon;
	}

	public void setIcon(String icon) {
		this.icon = icon;
	}

	public Integer getOrderNumber() {
		return orderNumber;
	}

	public void setOrderNumber(Integer orderNumber) {
		this.orderNumber = orderNumber;
	}
}
