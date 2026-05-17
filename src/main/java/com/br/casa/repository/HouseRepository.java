package com.br.casa.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import com.br.casa.models.House;

@Repository
public interface HouseRepository extends JpaRepository<House, Long>, JpaSpecificationExecutor<House> {

	List<House> findAllByUserIdOrderByCreatedAtAsc(Long userId);

	Optional<House> findByUserIdAndDefaultHouseTrue(Long userId);

	Optional<House> findByIdAndUserId(Long id, Long userId);

	boolean existsByUserIdAndDefaultHouseTrue(Long userId);
}
