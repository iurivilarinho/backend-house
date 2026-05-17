package com.br.casa.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

@Schema(description = "Payload de comando enviado a um dispositivo. JSON livre — depende do tipo.")
public class DeviceCommandRequest {

	@NotBlank(message = "O payload do comando nao pode ser vazio.")
	@Schema(description = "Payload JSON. Exemplo para LIGHT/OUTLET: {\"on\":true}.",
			example = "{\"on\":true}")
	private String payload;

	public String getPayload() {
		return payload;
	}

	public void setPayload(String payload) {
		this.payload = payload;
	}
}
