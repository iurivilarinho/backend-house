package com.br.casa.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import com.br.casa.models.DeviceEvent;

@Repository
public interface DeviceEventRepository extends JpaRepository<DeviceEvent, Long>, JpaSpecificationExecutor<DeviceEvent> {
}
