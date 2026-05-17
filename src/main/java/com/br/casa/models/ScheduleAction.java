package com.br.casa.models;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Acao executada quando uma rotina dispara.")
public enum ScheduleAction {

	TURN_ON("Liga o dispositivo"),
	TURN_OFF("Desliga o dispositivo"),
	TOGGLE("Alterna o estado atual");

	private final String description;

	ScheduleAction(String description) {
		this.description = description;
	}

	public String getDescription() {
		return description;
	}
}
