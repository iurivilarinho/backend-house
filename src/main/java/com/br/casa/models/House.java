package com.br.casa.models;

import java.time.LocalDateTime;

import com.br.casa.request.HouseRequest;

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
@Table(name = "houses", indexes = {
		@Index(name = "idx_house_user", columnList = "fk_Id_User"),
		@Index(name = "idx_house_default", columnList = "fk_Id_User,default_house")
})
@Schema(name = "House", description = "Entidade que representa uma casa cadastrada por um usuario.")
public class House {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Schema(description = "Identificador unico da casa.", example = "1")
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "fk_Id_User", nullable = false,
			foreignKey = @ForeignKey(name = "FK_FROM_TBHOUSE_FOR_TBUSER"))
	@Schema(description = "Usuario proprietario da casa.")
	private User user;

	@Column(name = "name", length = 100, nullable = false)
	@Schema(description = "Nome amigavel da casa.", example = "Casa de Praia")
	private String name;

	@Column(name = "default_house", nullable = false)
	@Schema(description = "Indica se e a casa padrao do usuario. Apenas uma por usuario pode ser padrao.")
	private boolean defaultHouse;

	@Column(name = "kwh_tariff")
	@Schema(description = "Tarifa em R$/kWh paga a concessionaria. Usado para estimar custo.", example = "0.95")
	private Double kwhTariff;

	@Column(name = "created_at", updatable = false, nullable = false)
	@Schema(description = "Data de criacao.")
	private LocalDateTime createdAt;

	@Column(name = "updated_at", nullable = false)
	@Schema(description = "Data da ultima atualizacao.")
	private LocalDateTime updatedAt;

	public House() {
	}

	public House(User user, HouseRequest request, boolean defaultHouse) {
		this.user = user;
		this.name = request.getName().trim();
		this.defaultHouse = defaultHouse;
		this.kwhTariff = request.getKwhTariff();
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

	public void apply(HouseRequest request) {
		this.name = request.getName().trim();
		this.kwhTariff = request.getKwhTariff();
	}

	public Double getKwhTariff() {
		return kwhTariff;
	}

	public void setKwhTariff(Double kwhTariff) {
		this.kwhTariff = kwhTariff;
	}

	public Long getId() {
		return id;
	}

	public User getUser() {
		return user;
	}

	public void setUser(User user) {
		this.user = user;
	}

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public boolean isDefaultHouse() {
		return defaultHouse;
	}

	public void setDefaultHouse(boolean defaultHouse) {
		this.defaultHouse = defaultHouse;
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
		if (!(other instanceof House)) return false;
		House h = (House) other;
		return this.id != null && this.id.equals(h.id);
	}

	@Override
	public int hashCode() {
		return getClass().hashCode();
	}
}
