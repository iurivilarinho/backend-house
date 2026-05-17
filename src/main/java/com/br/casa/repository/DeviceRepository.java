package com.br.casa.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import com.br.casa.models.Device;

@Repository
public interface DeviceRepository extends JpaRepository<Device, Long>, JpaSpecificationExecutor<Device> {

	List<Device> findAllByHouseIdOrderByNameAsc(Long houseId);

	List<Device> findAllByRoomIdOrderByNameAsc(Long roomId);

	List<Device> findAllByNodeIdOrderByPinAsc(Long nodeId);

	Optional<Device> findByNodeIdAndPin(Long nodeId, Integer pin);
}
