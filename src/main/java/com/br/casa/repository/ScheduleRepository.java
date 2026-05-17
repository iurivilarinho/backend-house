package com.br.casa.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.br.casa.models.Schedule;

@Repository
public interface ScheduleRepository extends JpaRepository<Schedule, Long> {

	List<Schedule> findAllByDeviceIdOrderByTriggerTimeAsc(Long deviceId);

	List<Schedule> findAllByDeviceHouseIdOrderByTriggerTimeAsc(Long houseId);

	List<Schedule> findAllByActiveTrue();
}
