package com.br.casa.response;

import com.br.casa.models.Device;
import com.br.casa.models.DeviceType;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Retorno completo de um dispositivo.")
public class DeviceResponse {

	@Schema(description = "Identificador do dispositivo.", example = "1")
	private Long id;

	@Schema(description = "Identificador da casa.", example = "1")
	private Long houseId;

	@Schema(description = "Identificador do comodo. Pode ser nulo.", example = "1")
	private Long roomId;

	@Schema(description = "Identificador do node.", example = "1")
	private Long nodeId;

	@Schema(description = "Pino fisico do Arduino.", example = "22")
	private Integer pin;

	@Schema(description = "Nome amigavel.", example = "Luz da sala")
	private String name;

	@Schema(description = "Tipo do dispositivo.")
	private DeviceType type;

	@Schema(description = "Estado atual em JSON.", example = "{\"on\":true}")
	private String state;

	@Schema(description = "Configuracao especifica em JSON.")
	private String config;

	@Schema(description = "Potencia nominal em Watts.")
	private Integer powerWatts;

	@Schema(description = "Tensao nominal em Volts.")
	private Integer voltageVolts;

	@Schema(description = "Indica se o node correspondente esta online.", example = "true")
	private boolean nodeOnline;

	public DeviceResponse(Device device) {
		this.id = device.getId();
		this.houseId = device.getHouse().getId();
		this.roomId = device.getRoom() != null ? device.getRoom().getId() : null;
		this.nodeId = device.getNode().getId();
		this.pin = device.getPin();
		this.name = device.getName();
		this.type = device.getType();
		this.state = device.getState();
		this.config = device.getConfig();
		this.powerWatts = device.getPowerWatts();
		this.voltageVolts = device.getVoltageVolts();
		this.nodeOnline = device.getNode().isOnline();
	}

	public Long getId() {
		return id;
	}

	public Long getHouseId() {
		return houseId;
	}

	public Long getRoomId() {
		return roomId;
	}

	public Long getNodeId() {
		return nodeId;
	}

	public Integer getPin() {
		return pin;
	}

	public String getName() {
		return name;
	}

	public DeviceType getType() {
		return type;
	}

	public String getState() {
		return state;
	}

	public String getConfig() {
		return config;
	}

	public Integer getPowerWatts() {
		return powerWatts;
	}

	public Integer getVoltageVolts() {
		return voltageVolts;
	}

	public boolean isNodeOnline() {
		return nodeOnline;
	}
}
