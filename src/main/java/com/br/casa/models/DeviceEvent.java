package com.br.casa.models;

import java.time.LocalDateTime;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

@Entity
@Table(name = "device_events", indexes = {
		@Index(name = "idx_event_device", columnList = "fk_Id_Device"),
		@Index(name = "idx_event_occurred_at", columnList = "occurred_at")
})
@Schema(name = "DeviceEvent", description = "Registro auditavel de cada acionamento de dispositivo.")
public class DeviceEvent {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Schema(description = "Identificador do evento.", example = "1")
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "fk_Id_Device", nullable = false,
			foreignKey = @ForeignKey(name = "FK_FROM_TBDEVICEEVENT_FOR_TBDEVICE"))
	@Schema(description = "Dispositivo acionado.")
	private Device device;

	@Column(name = "occurred_at", updatable = false, nullable = false)
	@Schema(description = "Quando o acionamento ocorreu.")
	private LocalDateTime occurredAt;

	@Enumerated(EnumType.STRING)
	@Column(name = "origin", length = 20, nullable = false)
	@Schema(description = "Origem do acionamento.")
	private DeviceEventOrigin origin;

	@Column(name = "payload", columnDefinition = "TEXT")
	@Schema(description = "Payload do comando em JSON.")
	private String payload;

	@Column(name = "created_at", updatable = false, nullable = false)
	private LocalDateTime createdAt;

	public DeviceEvent() {
	}

	public DeviceEvent(Device device, DeviceEventOrigin origin, String payload) {
		this.device = device;
		this.origin = origin;
		this.payload = payload;
	}

	@PrePersist
	private void prePersist() {
		LocalDateTime now = LocalDateTime.now();
		this.occurredAt = now;
		this.createdAt = now;
	}

	public Long getId() {
		return id;
	}

	public Device getDevice() {
		return device;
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

	public LocalDateTime getCreatedAt() {
		return createdAt;
	}

	@Override
	public boolean equals(Object other) {
		if (this == other) return true;
		if (!(other instanceof DeviceEvent)) return false;
		DeviceEvent e = (DeviceEvent) other;
		return this.id != null && this.id.equals(e.id);
	}

	@Override
	public int hashCode() {
		return getClass().hashCode();
	}
}
