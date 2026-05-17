package com.br.casa.authentication.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import com.br.casa.authentication.models.PermissionResource;

@Repository
public interface PermissionResourceRepository
		extends JpaRepository<PermissionResource, Long>, JpaSpecificationExecutor<PermissionResource> {

}

