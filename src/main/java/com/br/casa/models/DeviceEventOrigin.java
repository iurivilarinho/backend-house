package com.br.casa.models;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Origem do evento de acionamento de um dispositivo.")
public enum DeviceEventOrigin {

	APP("Comando enviado pelo aplicativo"),
	SCHEDULE("Comando disparado por agendamento"),
	SCENE("Comando disparado por uma cena"),
	PHYSICAL("Acionamento fisico no interruptor de parede"),
	SYSTEM("Acionamento automatico do sistema");

	private final String description;

	DeviceEventOrigin(String description) {
		this.description = description;
	}

	public String getDescription() {
		return description;
	}
}
