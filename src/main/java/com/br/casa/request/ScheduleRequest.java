package com.br.casa.request;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Set;

import org.springframework.format.annotation.DateTimeFormat;

import com.br.casa.models.ScheduleAction;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@Schema(description = "Payload para criacao ou atualizacao de uma rotina.")
public class ScheduleRequest {

	@Size(max = 100, message = "Nome deve ter no maximo 100 caracteres.")
	@Schema(description = "Nome amigavel.", example = "Acende sala ao anoitecer")
	private String name;

	@NotNull(message = "A acao e obrigatoria.")
	@Schema(description = "Acao a executar (TURN_ON, TURN_OFF ou TOGGLE).")
	private ScheduleAction action;

	@NotNull(message = "O horario e obrigatorio.")
	@DateTimeFormat(iso = DateTimeFormat.ISO.TIME)
	@Schema(description = "Hora do disparo no formato HH:mm.", example = "18:30")
	private LocalTime triggerTime;

	@NotEmpty(message = "Informe pelo menos um dia da semana.")
	@Schema(description = "Dias da semana em que a rotina dispara.",
			example = "[\"MONDAY\",\"TUESDAY\"]")
	private Set<DayOfWeek> daysOfWeek;

	@DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
	@Schema(description = "Data inicial. Opcional.")
	private LocalDate startDate;

	@DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
	@Schema(description = "Data final. Nulo = indeterminado.")
	private LocalDate endDate;

	@Schema(description = "Permite desabilitar a rotina sem deletar.", example = "true")
	private Boolean active;

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public ScheduleAction getAction() {
		return action;
	}

	public void setAction(ScheduleAction action) {
		this.action = action;
	}

	public LocalTime getTriggerTime() {
		return triggerTime;
	}

	public void setTriggerTime(LocalTime triggerTime) {
		this.triggerTime = triggerTime;
	}

	public Set<DayOfWeek> getDaysOfWeek() {
		return daysOfWeek;
	}

	public void setDaysOfWeek(Set<DayOfWeek> daysOfWeek) {
		this.daysOfWeek = daysOfWeek;
	}

	public LocalDate getStartDate() {
		return startDate;
	}

	public void setStartDate(LocalDate startDate) {
		this.startDate = startDate;
	}

	public LocalDate getEndDate() {
		return endDate;
	}

	public void setEndDate(LocalDate endDate) {
		this.endDate = endDate;
	}

	public Boolean getActive() {
		return active;
	}

	public void setActive(Boolean active) {
		this.active = active;
	}
}
