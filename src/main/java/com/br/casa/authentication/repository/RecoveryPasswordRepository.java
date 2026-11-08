package com.br.casa.authentication.repository;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.br.casa.authentication.models.RecoveryPassword;

@Repository
public interface RecoveryPasswordRepository extends JpaRepository<RecoveryPassword, Long> {

	List<RecoveryPassword> findByUserIdAndExpirationDateAfter(Long userId, LocalDateTime now);

	void deleteByUserId(Long userId);

}
