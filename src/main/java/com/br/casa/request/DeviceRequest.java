package com.br.casa.request;

import com.br.casa.models.DeviceType;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@Schema(description = "Payload para criacao ou atualizacao de um dispositivo.")
public class DeviceRequest {

	@NotBlank(message = "O nome do dispositivo nao pode ser vazio.")
	@Size(max = 100, message = "O nome do dispositivo deve ter no maximo 100 caracteres.")
	@Schema(description = "Nome amigavel.", example = "Luz da sala")
	private String name;

	@NotNull(message = "O tipo do dispositivo e obrigatorio.")
	@Schema(description = "Tipo do dispositivo (define UI no app).")
	private DeviceType type;

	@NotNull(message = "O node do dispositivo e obrigatorio.")
	@Schema(description = "Identificador do Arduino node.", example = "1")
	private Long nodeId;

	@Schema(description = "Identificador do comodo. Opcional.", example = "1")
	private Long roomId;

	@NotNull(message = "O pino do dispositivo e obrigatorio.")
	@Min(value = 0, message = "Pino invalido.")
	@Max(value = 99, message = "Pino invalido.")
	@Schema(description = "Pino fisico no Arduino.", example = "22")
	private Integer pin;

	@Schema(description = "Configuracao especifica do tipo em JSON.", example = "{\"invertRelay\":true}")
	private String config;

	@Min(value = 1, message = "Potencia deve ser maior que zero.")
	@Max(value = 100000, message = "Potencia muito alta.")
	@Schema(description = "Potencia nominal em Watts. Opcional. Usado para estimar consumo.", example = "60")
	private Integer powerWatts;

	@Min(value = 1, message = "Tensao deve ser maior que zero.")
	@Max(value = 1000, message = "Tensao muito alta.")
	@Schema(description = "Tensao nominal em Volts. Opcional.", example = "127")
	private Integer voltageVolts;

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public DeviceType getType() {
		return type;
	}

	public void setType(DeviceType type) {
		this.type = type;
	}

	public Long getNodeId() {
		return nodeId;
	}

	public void setNodeId(Long nodeId) {
		this.nodeId = nodeId;
	}

	public Long getRoomId() {
		return roomId;
	}

	public void setRoomId(Long roomId) {
		this.roomId = roomId;
	}

	public Integer getPin() {
		return pin;
	}

	public void setPin(Integer pin) {
		this.pin = pin;
	}

	public String getConfig() {
		return config;
	}

	public void setConfig(String config) {
		this.config = config;
	}

	public Integer getPowerWatts() {
		return powerWatts;
	}

	public void setPowerWatts(Integer powerWatts) {
		this.powerWatts = powerWatts;
	}

	public Integer getVoltageVolts() {
		return voltageVolts;
	}

	public void setVoltageVolts(Integer voltageVolts) {
		this.voltageVolts = voltageVolts;
	}
}
