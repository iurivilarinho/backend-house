package com.br.casa.authentication.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.br.casa.authentication.models.Resource;

@Repository
public interface ResourceRepository extends JpaRepository<Resource, Long> {

}

