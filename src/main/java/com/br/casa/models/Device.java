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
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(name = "devices", indexes = {
		@Index(name = "idx_device_house", columnList = "fk_Id_House"),
		@Index(name = "idx_device_node", columnList = "fk_Id_Node"),
		@Index(name = "idx_device_room", columnList = "fk_Id_Room")
}, uniqueConstraints = @UniqueConstraint(name = "uk_device_node_pin",
		columnNames = { "fk_Id_Node", "pin" }))
@Schema(name = "Device", description = "Dispositivo controlavel via Arduino (luz, tomada, ventilador etc.).")
public class Device {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Schema(description = "Identificador unico do dispositivo.", example = "1")
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "fk_Id_House", nullable = false,
			foreignKey = @ForeignKey(name = "FK_FROM_TBDEVICE_FOR_TBHOUSE"))
	@Schema(description = "Casa do dispositivo (denormalizado para tornar query e topico MQTT diretos).")
	private House house;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "fk_Id_Room",
			foreignKey = @ForeignKey(name = "FK_FROM_TBDEVICE_FOR_TBROOM"))
	@Schema(description = "Comodo do dispositivo. Pode ser nulo (dispositivo na area comum).")
	private Room room;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "fk_Id_Node", nullable = false,
			foreignKey = @ForeignKey(name = "FK_FROM_TBDEVICE_FOR_TBARDUINONODE"))
	@Schema(description = "Node Arduino responsavel.")
	private ArduinoNode node;

	@Column(name = "pin", nullable = false)
	@Schema(description = "Pino fisico do Arduino onde o rele esta ligado.", example = "22")
	private Integer pin;

	@Column(name = "name", length = 100, nullable = false)
	@Schema(description = "Nome amigavel.", example = "Luz da sala")
	private String name;

	@Enumerated(EnumType.STRING)
	@Column(name = "type", length = 30, nullable = false)
	@Schema(description = "Tipo do dispositivo (define UI no app).")
	private DeviceType type;

	@Column(name = "state", columnDefinition = "TEXT")
	@Schema(description = "Estado atual em JSON.", example = "{\"on\":true}")
	private String state;

	@Column(name = "config", columnDefinition = "TEXT")
	@Schema(description = "Configuracao especifica do tipo em JSON.")
	private String config;

	@Column(name = "power_watts")
	@Schema(description = "Potencia nominal do dispositivo em Watts. Usado para estimar consumo a partir do tempo ligado.", example = "60")
	private Integer powerWatts;

	@Column(name = "voltage_volts")
	@Schema(description = "Tensao nominal do dispositivo em Volts.", example = "127")
	private Integer voltageVolts;

	@Column(name = "created_at", updatable = false, nullable = false)
	private LocalDateTime createdAt;

	@Column(name = "updated_at", nullable = false)
	private LocalDateTime updatedAt;

	public Device() {
	}

	public Device(House house, Room room, ArduinoNode node, Integer pin, String name, DeviceType type, String config) {
		this.house = house;
		this.room = room;
		this.node = node;
		this.pin = pin;
		this.name = name;
		this.type = type;
		this.config = config;
	}

	@PrePersist
	private void prePersist() {
		LocalDateTime now = LocalDateTime.now();
		this.createdAt = now;
		this.updatedAt = now;
		if (this.state == null || this.state.isBlank()) {
			this.state = "{\"on\":false}";
		}
	}

	@PreUpdate
	private void preUpdate() {
		this.updatedAt = LocalDateTime.now();
	}

	public Long getId() {
		return id;
	}

	public House getHouse() {
		return house;
	}

	public void setHouse(House house) {
		this.house = house;
	}

	public Room getRoom() {
		return room;
	}

	public void setRoom(Room room) {
		this.room = room;
	}

	public ArduinoNode getNode() {
		return node;
	}

	public void setNode(ArduinoNode node) {
		this.node = node;
	}

	public Integer getPin() {
		return pin;
	}

	public void setPin(Integer pin) {
		this.pin = pin;
	}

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

	public String getState() {
		return state;
	}

	public void setState(String state) {
		this.state = state;
	}

	public String getConfig() {
		return config;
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

	public void setConfig(String config) {
		this.config = config;
	}

	public LocalDateTime getCreatedAt() {
		return createdAt;
	}

	public LocalDateTime getUpdatedAt() {
		return updatedAt;
	}

	@Override
	public boolean equals(Object other) {
		if (this == other) return true;
		if (!(other instanceof Device)) return false;
		Device d = (Device) other;
		return this.id != null && this.id.equals(d.id);
	}

	@Override
	public int hashCode() {
		return getClass().hashCode();
	}
}
