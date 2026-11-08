package com.br.casa.authentication.models;

import java.time.LocalDateTime;

import com.br.casa.models.User;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "tbRecoveryPassword")
@Schema(name = "RecoveryPassword", description = "Link de recuperação de senha pendente de um usuário. Só o hash SHA-256 do código é guardado.")
public class RecoveryPassword {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Schema(description = "Chave primária do registro de recuperação de senha.", example = "10")
	private Long id;

	@Column(name = "code_hash", length = 64, nullable = false)
	@Schema(description = "SHA-256 (hex) do código do link de recuperação.")
	private String codeHash;

	@Column(nullable = false)
	@Schema(description = "Data/hora de expiração do código.", example = "2026-02-10T23:59:59")
	private LocalDateTime expirationDate;

	@Column(name = "failed_attempts", nullable = false, columnDefinition = "integer default 0")
	@Schema(description = "Quantidade de códigos errados informados para este link.")
	private int failedAttempts;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "fk_Id_User", nullable = false, foreignKey = @ForeignKey(name = "FK_FROM_TBRECOVERYPASSWORD_FOR_TBUSER"))
	@Schema(description = "Usuário associado ao código de recuperação.")
	private User user;

	public RecoveryPassword() {
	}

	public RecoveryPassword(String codeHash, LocalDateTime expirationDate, User user) {
		this.codeHash = codeHash;
		this.expirationDate = expirationDate;
		this.user = user;
	}

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public String getCodeHash() {
		return codeHash;
	}

	public void setCodeHash(String codeHash) {
		this.codeHash = codeHash;
	}

	public LocalDateTime getExpirationDate() {
		return expirationDate;
	}

	public void setExpirationDate(LocalDateTime expirationDate) {
		this.expirationDate = expirationDate;
	}

	public int getFailedAttempts() {
		return failedAttempts;
	}

	public void setFailedAttempts(int failedAttempts) {
		this.failedAttempts = failedAttempts;
	}

	public User getUser() {
		return user;
	}

	public void setUser(User user) {
		this.user = user;
	}
}
