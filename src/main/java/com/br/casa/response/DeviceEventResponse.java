package com.br.casa.response;

import java.time.LocalDateTime;

import com.br.casa.models.DeviceEvent;
import com.br.casa.models.DeviceEventOrigin;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Retorno completo de um evento de dispositivo.")
public class DeviceEventResponse {

	@Schema(description = "Identificador do evento.", example = "1")
	private Long id;

	@Schema(description = "Identificador do dispositivo.", example = "1")
	private Long deviceId;

	@Schema(description = "Quando o acionamento ocorreu.")
	private LocalDateTime occurredAt;

	@Schema(description = "Origem do acionamento.")
	private DeviceEventOrigin origin;

	@Schema(description = "Payload em JSON.")
	private String payload;

	public DeviceEventResponse(DeviceEvent event) {
		this.id = event.getId();
		this.deviceId = event.getDevice().getId();
		this.occurredAt = event.getOccurredAt();
		this.origin = event.getOrigin();
		this.payload = event.getPayload();
	}

	public Long getId() {
		return id;
	}

	public Long getDeviceId() {
		return deviceId;
	}

	public LocalDateTime getOccurredAt() {
		return occurredAt;
	}

	public DeviceEventOrigin getOrigin() {
		return origin;
	}

	public String getPayload() {
		return payload;
	}
}
