package com.br.casa.models;

import java.time.LocalDateTime;

import com.br.casa.request.ArduinoNodeRequest;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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
@Table(name = "arduino_nodes", indexes = {
		@Index(name = "idx_node_house", columnList = "fk_Id_House")
}, uniqueConstraints = @UniqueConstraint(name = "uk_node_mac", columnNames = "mac"))
@Schema(name = "ArduinoNode", description = "Arduino instalado em uma casa.")
public class ArduinoNode {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Schema(description = "Identificador unico do node.", example = "1")
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "fk_Id_House", nullable = false,
			foreignKey = @ForeignKey(name = "FK_FROM_TBARDUINONODE_FOR_TBHOUSE"))
	@Schema(description = "Casa onde o node esta instalado.")
	private House house;

	@Column(name = "name", length = 100, nullable = false)
	@Schema(description = "Nome amigavel.", example = "Arduino Sala")
	private String name;

	@Column(name = "mac", length = 17, nullable = false)
	@Schema(description = "MAC address.", example = "DE:AD:BE:EF:00:01")
	private String mac;

	@Column(name = "last_ip", length = 45)
	@Schema(description = "Ultimo IP conhecido na rede local.", example = "192.168.0.42")
	private String lastIp;

	@Column(name = "online", nullable = false)
	@Schema(description = "Indica se o node esta online (via LWT do MQTT).")
	private boolean online;

	@Column(name = "last_connected_at")
	@Schema(description = "Data e hora da ultima conexao bem-sucedida.")
	private LocalDateTime lastConnectedAt;

	@Column(name = "created_at", updatable = false, nullable = false)
	private LocalDateTime createdAt;

	@Column(name = "updated_at", nullable = false)
	private LocalDateTime updatedAt;

	public ArduinoNode() {
	}

	public ArduinoNode(House house, ArduinoNodeRequest request) {
		this.house = house;
		this.online = false;
		apply(request);
	}

	@PrePersist
	private void prePersist() {
		LocalDateTime now = LocalDateTime.now();
		this.createdAt = now;
		this.updatedAt = now;
	}

	@PreUpdate
	private void preUpdate() {
		this.updatedAt = LocalDateTime.now();
	}

	public void apply(ArduinoNodeRequest request) {
		this.name = request.getName().trim();
		this.mac = normalizeMac(request.getMac());
	}

	public static String normalizeMac(String mac) {
		return mac == null ? null : mac.trim().toUpperCase().replace('-', ':');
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

	public String getLastIp() {
		return lastIp;
	}

	public void setLastIp(String lastIp) {
		this.lastIp = lastIp;
	}

	public boolean isOnline() {
		return online;
	}

	public void setOnline(boolean online) {
		this.online = online;
	}

	public LocalDateTime getLastConnectedAt() {
		return lastConnectedAt;
	}

	public void setLastConnectedAt(LocalDateTime lastConnectedAt) {
		this.lastConnectedAt = lastConnectedAt;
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
		if (!(other instanceof ArduinoNode)) return false;
		ArduinoNode n = (ArduinoNode) other;
		return this.id != null && this.id.equals(n.id);
	}

	@Override
	public int hashCode() {
		return getClass().hashCode();
	}
}
