package com.br.casa.specification;

import org.springframework.data.jpa.domain.Specification;

import com.br.casa.models.Device;
import com.br.casa.models.DeviceType;

import jakarta.persistence.criteria.Predicate;

public class DeviceSpecification {

	private DeviceSpecification() {
	}

	public static Specification<Device> ofHouse(Long houseId) {
		if (houseId == null) {
			return Specification.where(null);
		}
		return (root, query, cb) -> cb.equal(root.get("house").get("id"), houseId);
	}

	public static Specification<Device> ofRoom(Long roomId) {
		if (roomId == null) {
			return Specification.where(null);
		}
		return (root, query, cb) -> cb.equal(root.get("room").get("id"), roomId);
	}

	public static Specification<Device> ofNode(Long nodeId) {
		if (nodeId == null) {
			return Specification.where(null);
		}
		return (root, query, cb) -> cb.equal(root.get("node").get("id"), nodeId);
	}

	public static Specification<Device> ofType(DeviceType type) {
		if (type == null) {
			return Specification.where(null);
		}
		return (root, query, cb) -> cb.equal(root.get("type"), type);
	}

	public static Specification<Device> nameOrRoomNameContains(String term) {
		if (term == null || term.isBlank()) {
			return Specification.where(null);
		}
		String like = "%" + term.toLowerCase().trim() + "%";
		return (root, query, cb) -> {
			Predicate nameMatch = cb.like(cb.lower(root.get("name")), like);
			Predicate roomNameMatch = cb.like(cb.lower(root.get("room").get("name")), like);
			return cb.or(nameMatch, roomNameMatch);
		};
	}
}
