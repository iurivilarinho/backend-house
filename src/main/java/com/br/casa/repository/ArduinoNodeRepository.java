package com.br.casa.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import com.br.casa.models.ArduinoNode;

@Repository
public interface ArduinoNodeRepository extends JpaRepository<ArduinoNode, Long>, JpaSpecificationExecutor<ArduinoNode> {

	List<ArduinoNode> findAllByHouseIdOrderByNameAsc(Long houseId);

	Optional<ArduinoNode> findByIdAndHouseId(Long id, Long houseId);

	Optional<ArduinoNode> findByMac(String mac);

	boolean existsByMac(String mac);
}
