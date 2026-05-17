package com.br.casa.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.br.casa.models.Address;

@Repository
public interface AddressRepository extends JpaRepository<Address, Long> {

}
