package com.br.casa.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import com.br.casa.models.Room;

@Repository
public interface RoomRepository extends JpaRepository<Room, Long>, JpaSpecificationExecutor<Room> {

	List<Room> findAllByHouseIdOrderByOrderNumberAscIdAsc(Long houseId);

	Optional<Room> findByIdAndHouseId(Long id, Long houseId);
}
