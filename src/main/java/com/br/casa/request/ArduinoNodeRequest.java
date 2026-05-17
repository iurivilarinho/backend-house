package com.br.casa.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@Schema(description = "Payload para criacao ou atualizacao de um Arduino node.")
public class ArduinoNodeRequest {

	@NotBlank(message = "O nome do node nao pode ser vazio.")
	@Size(max = 100, message = "O nome do node deve ter no maximo 100 caracteres.")
	@Schema(description = "Nome amigavel.", example = "Arduino Sala")
	private String name;

	@NotBlank(message = "O MAC address e obrigatorio.")
	@Pattern(regexp = "^([0-9A-Fa-f]{2}[:-]){5}[0-9A-Fa-f]{2}$",
			message = "MAC address invalido. Use AA:BB:CC:DD:EE:FF.")
	@Schema(description = "MAC address do shield Ethernet.", example = "DE:AD:BE:EF:00:01")
	private String mac;

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public String getMac() {
		return mac;
	}

	public void setMac(String mac) {
		this.mac = mac;
	}
}
