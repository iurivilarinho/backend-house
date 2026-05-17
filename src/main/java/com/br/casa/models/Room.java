package com.br.casa.models;

import java.time.LocalDateTime;

import com.br.casa.request.RoomRequest;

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

@Entity
@Table(name = "rooms", indexes = {
		@Index(name = "idx_room_house", columnList = "fk_Id_House")
})
@Schema(name = "Room", description = "Comodo dentro de uma casa.")
public class Room {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Schema(description = "Identificador unico do comodo.", example = "1")
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "fk_Id_House", nullable = false,
			foreignKey = @ForeignKey(name = "FK_FROM_TBROOM_FOR_TBHOUSE"))
	@Schema(description = "Casa do comodo.")
	private House house;

	@Column(name = "name", length = 100, nullable = false)
	@Schema(description = "Nome do comodo.", example = "Sala")
	private String name;

	@Column(name = "icon", length = 50)
	@Schema(description = "Icone para o app.", example = "sofa")
	private String icon;

	@Column(name = "order_number", nullable = false)
	@Schema(description = "Ordem de exibicao.", example = "0")
	private Integer orderNumber;

	@Column(name = "created_at", updatable = false, nullable = false)
	private LocalDateTime createdAt;

	@Column(name = "updated_at", nullable = false)
	private LocalDateTime updatedAt;

	public Room() {
	}

	public Room(House house, RoomRequest request) {
		this.house = house;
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

	public void apply(RoomRequest request) {
		this.name = request.getName().trim();
		this.icon = request.getIcon();
		this.orderNumber = request.getOrderNumber() == null ? 0 : request.getOrderNumber();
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

	public String getIcon() {
		return icon;
	}

	public void setIcon(String icon) {
		this.icon = icon;
	}

	public Integer getOrderNumber() {
		return orderNumber;
	}

	public void setOrderNumber(Integer orderNumber) {
		this.orderNumber = orderNumber;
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
		if (!(other instanceof Room)) return false;
		Room r = (Room) other;
		return this.id != null && this.id.equals(r.id);
	}

	@Override
	public int hashCode() {
		return getClass().hashCode();
	}
}
