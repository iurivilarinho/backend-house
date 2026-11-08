package com.br.casa.authentication.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.br.casa.authentication.PasswordRecoveryService;
import com.br.casa.authentication.request.RecoveryPasswordRequest;
import com.br.casa.authentication.request.SendRecoveryEmailRequest;
import com.br.casa.authentication.request.ValidateRecoveryCodeRequest;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/auth/password-recovery")
@Tag(name = "Recuperação de Senha", description = "Endpoints para envio do link de recuperação, validação do código e redefinição de senha.")
public class PasswordRecoveryController {

	private final PasswordRecoveryService passwordRecoveryService;

	public PasswordRecoveryController(PasswordRecoveryService passwordRecoveryService) {
		this.passwordRecoveryService = passwordRecoveryService;
	}

	@PostMapping("/send")
	@Operation(summary = "Enviar link de recuperação por e-mail", description = "Envia ao e-mail informado um link de uso único que vale 1 hora. Responde igual quando o e-mail não existe.")
	@ApiResponse(responseCode = "204", description = "Pedido aceito.")
	@ApiResponse(responseCode = "429", description = "Muitos pedidos para o mesmo e-mail ou endereço.", content = @Content)
	public ResponseEntity<Void> send(@RequestBody SendRecoveryEmailRequest body, HttpServletRequest http) {
		passwordRecoveryService.sendRecoveryEmail(body.getEmail(), http.getRemoteAddr());
		return ResponseEntity.noContent().build();
	}

	@PostMapping("/validate")
	@Operation(summary = "Validar código de recuperação", description = "Valida se o código do link está correto e dentro do prazo. Cinco códigos errados apagam o link e bloqueiam o e-mail e o endereço por 15 minutos.")
	@ApiResponse(responseCode = "204", description = "Código válido.")
	@ApiResponse(responseCode = "403", description = "Código inválido ou expirado.", content = @Content)
	@ApiResponse(responseCode = "429", description = "Bloqueado por tentativas erradas.", content = @Content)
	public ResponseEntity<Void> validate(@RequestBody ValidateRecoveryCodeRequest body, HttpServletRequest http) {
		passwordRecoveryService.validateCode(body.getCode(), body.getEmail(), http.getRemoteAddr());
		return ResponseEntity.noContent().build();
	}

	@PostMapping("/reset")
	@Operation(summary = "Redefinir senha", description = "Redefine a senha com o código do link, encerra todas as sessões do usuário e avisa o dono da conta por e-mail.")
	@ApiResponse(responseCode = "204", description = "Senha redefinida com sucesso.")
	@ApiResponse(responseCode = "403", description = "Código inválido ou expirado.", content = @Content)
	@ApiResponse(responseCode = "429", description = "Bloqueado por tentativas erradas.", content = @Content)
	public ResponseEntity<Void> reset(@RequestBody @Valid RecoveryPasswordRequest body, HttpServletRequest http) {
		passwordRecoveryService.resetPassword(body, http.getRemoteAddr());
		return ResponseEntity.noContent().build();
	}
}