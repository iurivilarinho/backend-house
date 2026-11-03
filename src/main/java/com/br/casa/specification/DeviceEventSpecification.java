package com.br.casa.specification;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.jpa.domain.Specification;

import com.br.casa.models.DeviceEvent;
import com.br.casa.models.DeviceEventOrigin;

public class DeviceEventSpecification {

	private DeviceEventSpecification() {
	}

	public static Specification<DeviceEvent> ofDevice(Long deviceId) {
		if (deviceId == null) {
			return Specification.where(null);
		}
		return (root, query, cb) -> cb.equal(root.get("device").get("id"), deviceId);
	}

	public static Specification<DeviceEvent> ofHouse(Long houseId) {
		if (houseId == null) {
			return Specification.where(null);
		}
		return (root, query, cb) -> cb.equal(root.get("device").get("house").get("id"), houseId);
	}

	/** PLT-025: several origins combine with OR; an empty list is no filter. */
	public static Specification<DeviceEvent> ofOrigins(List<DeviceEventOrigin> origins) {
		if (origins == null || origins.isEmpty()) {
			return Specification.where(null);
		}
		return (root, query, cb) -> root.get("origin").in(origins);
	}

	public static Specification<DeviceEvent> between(LocalDateTime start, LocalDateTime end) {
		if (start == null && end == null) {
			return Specification.where(null);
		}
		return (root, query, cb) -> {
			if (start != null && end != null) {
				return cb.between(root.get("occurredAt"), start, end);
			}
			if (start != null) {
				return cb.greaterThanOrEqualTo(root.get("occurredAt"), start);
			}
			return cb.lessThanOrEqualTo(root.get("occurredAt"), end);
		};
	}
}
