package com.br.casa.response;

import java.time.LocalDateTime;

import com.br.casa.models.ArduinoNode;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Retorno completo de um Arduino node.")
public class ArduinoNodeResponse {

	@Schema(description = "Identificador do node.", example = "1")
	private Long id;

	@Schema(description = "Identificador da casa.", example = "1")
	private Long houseId;

	@Schema(description = "Nome amigavel.", example = "Arduino Sala")
	private String name;

	@Schema(description = "MAC address.", example = "DE:AD:BE:EF:00:01")
	private String mac;

	@Schema(description = "Ultimo IP conhecido.", example = "192.168.0.42")
	private String lastIp;

	@Schema(description = "Indica se o node esta online.", example = "true")
	private boolean online;

	@Schema(description = "Ultima conexao bem-sucedida.")
	private LocalDateTime lastConnectedAt;

	public ArduinoNodeResponse(ArduinoNode node) {
		this.id = node.getId();
		this.houseId = node.getHouse().getId();
		this.name = node.getName();
		this.mac = node.getMac();
		this.lastIp = node.getLastIp();
		this.online = node.isOnline();
		this.lastConnectedAt = node.getLastConnectedAt();
	}

	public Long getId() {
		return id;
	}

	public Long getHouseId() {
		return houseId;
	}

	public String getName() {
		return name;
	}

	public String getMac() {
		return mac;
	}

	public String getLastIp() {
		return lastIp;
	}

	public boolean isOnline() {
		return online;
	}

	public LocalDateTime getLastConnectedAt() {
		return lastConnectedAt;
	}
}
