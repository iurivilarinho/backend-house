package com.br.casa.models;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Tipos de dispositivos suportados pela automacao residencial.")
public enum DeviceType {

	LIGHT("Luz on/off"),
	OUTLET("Tomada on/off"),
	DIMMER("Iluminacao com intensidade 0-100"),
	FAN("Ventilador 0-3"),
	SENSOR_TEMP("Sensor de temperatura/umidade somente leitura"),
	CURTAIN("Cortina/persiana com posicao 0-100");

	private final String description;

	DeviceType(String description) {
		this.description = description;
	}

	public String getDescription() {
		return description;
	}
}
