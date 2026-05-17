package com.br.casa.response;

import com.br.casa.models.Room;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Retorno completo de um comodo.")
public class RoomResponse {

	@Schema(description = "Identificador do comodo.", example = "1")
	private Long id;

	@Schema(description = "Identificador da casa.", example = "1")
	private Long houseId;

	@Schema(description = "Nome do comodo.", example = "Sala")
	private String name;

	@Schema(description = "Icone para o app.", example = "sofa")
	private String icon;

	@Schema(description = "Ordem de exibicao.", example = "0")
	private Integer orderNumber;

	public RoomResponse(Room room) {
		this.id = room.getId();
		this.houseId = room.getHouse().getId();
		this.name = room.getName();
		this.icon = room.getIcon();
		this.orderNumber = room.getOrderNumber();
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

	public String getIcon() {
		return icon;
	}

	public Integer getOrderNumber() {
		return orderNumber;
	}
}
